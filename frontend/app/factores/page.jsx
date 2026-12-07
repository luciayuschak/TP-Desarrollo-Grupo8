'use client';

import { useEffect, useRef, useState } from 'react';
import Link from 'next/link';
import { API, fetchConsultor } from '../autenticacion';
import { prepararSonido, sonar } from '../alerta';

const BASE = `${API}/api/factores`;
const vacio = () => ({ codigo: '', nombre: '', descripcion: '', idCompetencia: '', nroOrden: '' });
const sinOrdenes = () => ({ disponibles: [], ocupados: [] });

async function solicitar(ruta = '', opciones = {}) {
  const respuesta = await fetchConsultor(`${BASE}${ruta}`, opciones);
  const datos = await respuesta.json().catch(() => ({}));
  if (!respuesta.ok) throw new Error(datos.error || 'No se pudo completar la operación.');
  return datos;
}

function validar(datos) {
  const errores = [];
  if (!datos.codigo.trim()) errores.push('Ingresar código.');
  else if (!/^\d+$/.test(datos.codigo) || !Number.isSafeInteger(Number(datos.codigo)) || Number(datos.codigo) <= 0)
    errores.push('El código debe ser un entero positivo válido.');
  if (!datos.nombre.trim()) errores.push('Ingresar nombre del factor.');
  if (!datos.descripcion.trim()) errores.push('Ingresar descripción.');
  if (!datos.idCompetencia) errores.push('Seleccionar competencia.');
  if (!datos.nroOrden) errores.push('Seleccionar número de orden.');
  return errores;
}

export default function GestionarFactores() {
  const [vista, setVista] = useState('lista');
  const [lista, setLista] = useState([]);
  const [seleccionado, setSeleccionado] = useState(null);
  const [filtros, setFiltros] = useState({ competencia: '', nombre: '' });
  const [busqueda, setBusqueda] = useState(null);
  const [datos, setDatos] = useState(vacio);
  const [competencias, setCompetencias] = useState([]);
  const [ordenes, setOrdenes] = useState(sinOrdenes);
  const [creado, setCreado] = useState(null);
  const [error, setError] = useState('');
  const [errorOrdenes, setErrorOrdenes] = useState('');
  const [ocupado, setOcupado] = useState(false);
  const [cargandoCompetencias, setCargandoCompetencias] = useState(true);
  const [cargandoOrdenes, setCargandoOrdenes] = useState(false);
  const codigoRef = useRef(null);

  useEffect(() => {
    let vigente = true;
    setCargandoCompetencias(true);
    solicitar('/competencias').then(r => { if (vigente) setCompetencias(r); })
      .catch(e => { if (vigente) setError(e.message); })
      .finally(() => { if (vigente) setCargandoCompetencias(false); });
    return () => { vigente = false; };
  }, [vista]);

  useEffect(() => {
    if (vista !== 'lista' || busqueda === null) return;
    let vigente = true;
    setOcupado(true); setSeleccionado(null); setError('');
    solicitar(`?${new URLSearchParams(busqueda)}`).then(r => { if (vigente) setLista(r); })
      .catch(e => { if (vigente) { setLista([]); setError(e.message); } })
      .finally(() => { if (vigente) setOcupado(false); });
    return () => { vigente = false; };
  }, [vista, busqueda]);

  useEffect(() => { if (vista === 'alta') codigoRef.current?.focus(); }, [vista]);

  useEffect(() => {
    if (vista !== 'alta' || !datos.idCompetencia) { setOrdenes(sinOrdenes()); setCargandoOrdenes(false); return; }
    let vigente = true;
    setCargandoOrdenes(true); setErrorOrdenes(''); setOrdenes(sinOrdenes());
    solicitar(`/ordenes?${new URLSearchParams({ idCompetencia: datos.idCompetencia })}`)
      .then(r => { if (vigente) setOrdenes(r); })
      .catch(e => { if (vigente) setErrorOrdenes(e.message); })
      .finally(() => { if (vigente) setCargandoOrdenes(false); });
    return () => { vigente = false; };
  }, [vista, datos.idCompetencia]);

  function buscar(e) {
    e.preventDefault();
    setBusqueda({ competencia: filtros.competencia, nombre: filtros.nombre });
  }
  function nuevo() { setError(''); setErrorOrdenes(''); setDatos(vacio()); setCreado(null); setVista('alta'); }
  function volver() { setError(''); setCreado(null); setVista('lista'); }
  function campo(c, valor) {
    setDatos(d => ({ ...d, [c]: valor, ...(c === 'idCompetencia' ? { nroOrden: '' } : {}) }));
  }

  async function aceptar(e) {
    e.preventDefault();
    if (ocupado) return;
    const sonido = prepararSonido();
    const errores = validar(datos);
    if (errores.length) { setError(errores.join('\n')); sonar(sonido); return; }
    setError(''); setOcupado(true);
    try {
      const r = await solicitar('', { method: 'POST', headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ ...datos, codigo: Number(datos.codigo), idCompetencia: Number(datos.idCompetencia), nroOrden: Number(datos.nroOrden) }) });
      setCreado(r); setBusqueda(b => b ?? { competencia: '', nombre: '' }); setVista('exito');
      sonido?.close().catch(() => {});
    } catch (e) {
      setError(e.message); sonar(sonido);
      if (datos.idCompetencia) {
        try {
          const r = await solicitar(`/ordenes?${new URLSearchParams({ idCompetencia: datos.idCompetencia })}`);
          setOrdenes(r);
          if (!r.disponibles.includes(Number(datos.nroOrden))) campo('nroOrden', '');
        } catch (_) { setErrorOrdenes('No se pudieron actualizar los números de orden.'); }
      }
    } finally { setOcupado(false); }
  }

  return <main className="contenedor gestionar-puestos gestionar-factores">
    <header className="cabecera"><h1>{vista === 'lista' ? 'Gestionar factores' : 'Dar de alta factor'}</h1></header>
    {error && <p className="panel error error-puesto" role="alert">{error}</p>}
    {vista === 'lista' && <section className="panel">
      <form className="alta-puesto busqueda-catalogo" onSubmit={buscar}>
        <div className="campos campos-factor-busqueda">
          <label>Nombre de competencia<input type="text" value={filtros.competencia} placeholder="Ingrese competencia..." maxLength={150} onChange={e => setFiltros(f => ({ ...f, competencia: e.target.value }))}/></label>
          <label>Nombre de factor<input type="text" value={filtros.nombre} placeholder="Ingrese factor..." maxLength={150} onChange={e => setFiltros(f => ({ ...f, nombre: e.target.value }))}/></label>
        </div>
        <div className="acciones acciones-busqueda-catalogo">
          <button type="button" className="principal" disabled={ocupado || cargandoCompetencias} onClick={() => competencias.length ? nuevo() : setError('Debe existir al menos una competencia para dar de alta un factor.')}>Nuevo</button>
          <button type="submit" disabled={ocupado}>Buscar</button>
        </div>
      </form>
      <h2 className="titulo-resultados-catalogo">Resultado de búsqueda</h2>
      {ocupado ? <p role="status">Cargando…</p> : <div className="tabla-scroll"><table>
        <thead><tr><th className="columna-seleccion" aria-label="Seleccionar factor"/><th>Código</th><th>Nombre del factor</th><th>Competencia</th></tr></thead>
        <tbody>{lista.map(f => <tr key={f.codigo} className={seleccionado === f.codigo ? 'elegida' : undefined}>
          <td className="columna-seleccion"><input type="radio" name="factorSeleccionado" aria-label={`Seleccionar factor ${f.codigo}`} checked={seleccionado === f.codigo} onChange={() => setSeleccionado(f.codigo)}/></td>
          <td>{f.codigo}</td><td>{f.nombre}</td><td>{f.competencia}</td>
        </tr>)}{!lista.length && <tr><td colSpan={4}>{busqueda === null ? 'Sin resultados para mostrar.' : 'No se encontraron factores.'}</td></tr>}</tbody>
      </table></div>}
      <div className="acciones acciones-resultados-catalogo"><button type="button" disabled>Eliminar</button><button type="button" disabled>Modificar</button></div>
      <div className="acciones pie-catalogo"><Link href="/gestion" className="boton-enlace">Salir</Link></div>
    </section>}
    {vista === 'alta' && <form className="panel alta-puesto" onSubmit={aceptar} noValidate>
      <fieldset disabled={ocupado}>
        <div className="campos campos-factor-alta">
          <label>Código *<input ref={codigoRef} type="text" inputMode="numeric" maxLength={16} value={datos.codigo} onChange={e => campo('codigo', e.target.value)} /></label>
          <label>Nombre *<input type="text" maxLength={150} value={datos.nombre} onChange={e => campo('nombre', e.target.value.toUpperCase().slice(0, 150))}/></label>
          <label>Competencia *<select value={datos.idCompetencia} onChange={e => campo('idCompetencia', e.target.value)}><option value="">Seleccione competencia...</option>{competencias.map(c => <option key={c.id} value={c.id}>{c.nombre}</option>)}</select></label>
          <label>Nro. de orden *<select value={datos.nroOrden} disabled={!datos.idCompetencia || cargandoOrdenes} onChange={e => campo('nroOrden', e.target.value)}><option value="">{cargandoOrdenes ? 'Cargando...' : 'Seleccione orden...'}</option>{ordenes.disponibles.map(n => <option key={n} value={n}>{n}</option>)}</select></label>
        </div>
        {datos.idCompetencia && !cargandoOrdenes && !errorOrdenes && <p className="ordenes-factor">Órdenes ocupados: {ordenes.ocupados.length ? ordenes.ocupados.join(', ') : 'ninguno'}. Seleccione un orden disponible.</p>}
        {errorOrdenes && <p className="error" role="alert">{errorOrdenes}</p>}
        <label className="descripcion-puesto">Descripción *<textarea rows={4} value={datos.descripcion} onChange={e => campo('descripcion', e.target.value.toUpperCase())}/></label>
        <div className="acciones pie-alta-catalogo"><button type="button" onClick={volver}>Salir</button><button type="submit" className="principal">{ocupado ? 'Guardando…' : 'Aceptar'}</button></div>
      </fieldset>
    </form>}
    {vista === 'exito' && creado && <section className="panel" role="status">
      <p>El factor <strong>{creado.nombre}</strong> se ha creado correctamente. ¿Desea cargar otro?</p>
      <div className="acciones"><button type="button" onClick={volver}>NO</button><button type="button" className="principal" onClick={nuevo}>SI</button></div>
    </section>}
  </main>;
}
