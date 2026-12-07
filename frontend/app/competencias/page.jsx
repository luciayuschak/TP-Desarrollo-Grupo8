'use client';

import { useEffect, useRef, useState } from 'react';
import Link from 'next/link';
import { API, fetchConsultor } from '../autenticacion';
import { prepararSonido, sonar } from '../alerta';

const BASE = `${API}/api/competencias`;
const vacio = () => ({ codigo: '', nombre: '', descripcion: '' });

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
  if (!datos.nombre.trim()) errores.push('Ingresar nombre de la competencia.');
  if (!datos.descripcion.trim()) errores.push('Ingresar descripción.');
  return errores;
}

export default function GestionarCompetencias() {
  const [vista, setVista] = useState('lista');
  const [lista, setLista] = useState([]);
  const [seleccionada, setSeleccionada] = useState(null);
  const [criterio, setCriterio] = useState('');
  const [busqueda, setBusqueda] = useState({ nombre: '' });
  const [datos, setDatos] = useState(vacio);
  const [creada, setCreada] = useState(null);
  const [error, setError] = useState('');
  const [ocupado, setOcupado] = useState(false);
  const codigoRef = useRef(null);

  useEffect(() => {
    if (vista !== 'lista') return;
    let vigente = true;
    setError(''); setOcupado(true); setSeleccionada(null);
    solicitar(`?${new URLSearchParams({ nombre: busqueda.nombre })}`)
      .then(resultado => { if (vigente) setLista(resultado); })
      .catch(e => { if (vigente) setError(e.message); })
      .finally(() => { if (vigente) setOcupado(false); });
    return () => { vigente = false; };
  }, [vista, busqueda]);

  useEffect(() => { if (vista === 'alta') codigoRef.current?.focus(); }, [vista]);

  function buscar(e) { e.preventDefault(); setBusqueda({ nombre: criterio }); }
  function nuevo() { setError(''); setDatos(vacio()); setCreada(null); setVista('alta'); }
  function volver() { setError(''); setCreada(null); setVista('lista'); }
  function campo(c, valor) { setDatos(d => ({ ...d, [c]: valor })); }

  async function aceptar(e) {
    e.preventDefault();
    if (ocupado) return;
    const sonido = prepararSonido();
    const errores = validar(datos);
    if (errores.length) { setError(errores.join('\n')); sonar(sonido); return; }
    setError(''); setOcupado(true);
    try {
      const respuesta = await solicitar('', { method: 'POST', headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ ...datos, codigo: Number(datos.codigo) }) });
      setCreada(respuesta); setVista('exito'); sonido?.close().catch(() => {});
    } catch (e) { setError(e.message); sonar(sonido); }
    finally { setOcupado(false); }
  }

  return <main className="contenedor gestionar-puestos gestionar-competencias">
    <header className="cabecera"><h1>{vista === 'lista' ? 'Gestionar competencias' : 'Dar de alta competencia'}</h1></header>
    {error && <p className="panel error error-puesto" role="alert">{error}</p>}
    {vista === 'lista' && <section className="panel">
      <form onSubmit={buscar} className="alta-puesto busqueda-catalogo">
        <label>Código o nombre de competencia<input type="text" value={criterio} maxLength={150} placeholder="Ingrese código o nombre..." onChange={e => setCriterio(e.target.value)} /></label>
        <div className="acciones acciones-busqueda-catalogo">
          <button type="button" className="principal" disabled={ocupado} onClick={nuevo}>Nuevo</button>
          <button type="submit" disabled={ocupado}>Buscar</button>
        </div>
      </form>
      <h2 className="titulo-resultados-catalogo">Resultado de búsqueda</h2>
      {ocupado ? <p role="status">Cargando…</p> : <div className="tabla-scroll"><table>
        <thead><tr><th className="columna-seleccion" aria-label="Seleccionar competencia"/><th>Código</th><th>Nombre de la competencia</th></tr></thead>
        <tbody>{lista.map(c => <tr key={c.codigo} className={seleccionada === c.codigo ? 'elegida' : undefined}>
          <td className="columna-seleccion"><input type="radio" name="competenciaSeleccionada" aria-label={`Seleccionar competencia ${c.codigo}`} checked={seleccionada === c.codigo} onChange={() => setSeleccionada(c.codigo)} /></td>
          <td>{c.codigo}</td><td>{c.nombre}</td>
        </tr>)}
          {!lista.length && <tr><td colSpan={3}>No se encontraron competencias.</td></tr>}
        </tbody>
      </table></div>}
      <div className="acciones acciones-resultados-catalogo">
        <button type="button" disabled>Eliminar</button>
        <button type="button" disabled>Modificar</button>
      </div>
      <div className="acciones pie-catalogo"><Link href="/gestion" className="boton-enlace">Salir</Link></div>
    </section>}
    {vista === 'alta' && <form className="panel alta-puesto" onSubmit={aceptar} noValidate>
      <fieldset disabled={ocupado}>
        <div className="campos">
          <label>Código<input ref={codigoRef} type="text" inputMode="numeric" maxLength={16} value={datos.codigo} onChange={e => campo('codigo', e.target.value)} /></label>
          <label>Nombre<input type="text" maxLength={150} value={datos.nombre} onChange={e => campo('nombre', e.target.value.toUpperCase().slice(0, 150))} /></label>
        </div>
        <label className="descripcion-puesto">Descripción<textarea rows={4} value={datos.descripcion} onChange={e => campo('descripcion', e.target.value.toUpperCase())} /></label>
        <div className="acciones pie-alta-catalogo"><button type="button" onClick={volver}>Salir</button><button type="submit" className="principal">{ocupado ? 'Guardando…' : 'Aceptar'}</button></div>
      </fieldset>
    </form>}
    {vista === 'exito' && creada && <section className="panel" role="status">
      <p>La competencia <strong>{creada.nombre}</strong> se ha creado correctamente. ¿Desea cargar otra?</p>
      <div className="acciones"><button type="button" className="principal" onClick={nuevo}>SI</button><button type="button" onClick={volver}>NO</button></div>
    </section>}
  </main>;
}
