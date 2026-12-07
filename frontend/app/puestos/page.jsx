'use client';

import { useEffect, useRef, useState } from 'react';
import Link from 'next/link';
import { API, fetchConsultor } from '../autenticacion';
import { prepararSonido, sonar } from '../alerta';

const BASE = `${API}/api/puestos`;
const filtrosVacios = () => ({ codigo: '', nombre: '', empresa: '' });
const opcionesUnicas = (puestos, campo) => [...new Set(puestos.map(p => String(p[campo])))];
const vacio = () => ({ codigo: '', nombre: '', descripcion: '', idEmpresa: '', caracteristicas: [{ idCompetencia: '', ponderacion: '' }] });

async function solicitar(ruta = '', opciones = {}) {
  const respuesta = await fetchConsultor(`${BASE}${ruta}`, opciones);
  const datos = await respuesta.json().catch(() => ({}));
  if (!respuesta.ok) throw new Error(datos.error || 'No se pudo completar la operación.');
  return datos;
}

function validar(datos) {
  const errores = [];
  if (!datos.codigo) errores.push('Ingresar código.');
  else if (!/^\d+$/.test(datos.codigo) || Number(datos.codigo) <= 0 || Number(datos.codigo) > 2147483647) errores.push('El código debe ser un entero positivo válido.');
  if (!datos.nombre.trim()) errores.push('Ingresar nombre del puesto.');
  if (!datos.descripcion.trim()) errores.push('Ingresar descripción.');
  if (!datos.idEmpresa) errores.push('Seleccionar empresa.');
  if (!datos.caracteristicas.length) errores.push('Agregar al menos una competencia.');
  const ids = new Set();
  datos.caracteristicas.forEach((c, i) => {
    const fila = `Característica ${i + 1}: `;
    if (!c.idCompetencia) errores.push(fila + 'seleccionar competencia.');
    else if (ids.has(c.idCompetencia)) errores.push(fila + 'la competencia está repetida.');
    else ids.add(c.idCompetencia);
    if (c.ponderacion === '') errores.push(fila + 'ingresar ponderación.');
    else if (!/^\d+(\.\d{1,2})?$/.test(c.ponderacion) || Number(c.ponderacion) < 0 || Number(c.ponderacion) > 10)
      errores.push(fila + 'la ponderación debe estar entre 0 y 10, con hasta dos decimales.');
  });
  return errores;
}

export default function GestionarPuestos() {
  const [vista, setVista] = useState('lista');
  const [lista, setLista] = useState([]);
  const [catalogo, setCatalogo] = useState([]);
  const [filtros, setFiltros] = useState(filtrosVacios);
  const [busqueda, setBusqueda] = useState(null);
  const [altaRealizada, setAltaRealizada] = useState(false);
  const [puestoSeleccionado, setPuestoSeleccionado] = useState(null);
  const [opciones, setOpciones] = useState(null);
  const [datos, setDatos] = useState(vacio);
  const [creado, setCreado] = useState(null);
  const [seleccionadas, setSeleccionadas] = useState([]);
  const [error, setError] = useState('');
  const [ocupado, setOcupado] = useState(false);
  const codigoRef = useRef(null);

  useEffect(() => {
    if (vista !== 'lista') return;
    let vigente = true;
    setOcupado(true);
    setPuestoSeleccionado(null);
    const cargar = async () => {
      const puestos = await solicitar();
      const resultados = busqueda
        ? await solicitar(`?${new URLSearchParams(busqueda)}`)
        : altaRealizada ? puestos : [];
      if (vigente) { setCatalogo(puestos); setLista(resultados); }
    };
    cargar()
      .catch(e => { if (vigente) setError(e.message); })
      .finally(() => { if (vigente) setOcupado(false); });
    return () => { vigente = false; };
  }, [vista, busqueda, altaRealizada]);

  useEffect(() => { if (vista === 'alta') codigoRef.current?.focus(); }, [vista]);

  function buscar(evento) {
    evento.preventDefault();
    if (ocupado) return;
    if (!Object.values(filtros).some(Boolean)) {
      setError('Se debe seleccionar al menos uno de los campos de búsqueda.');
      sonar(prepararSonido());
      return;
    }
    setError('');
    setBusqueda({ ...filtros });
  }

  async function nuevo() {
    if (ocupado) return;
    setError(''); setOcupado(true);
    try {
      setOpciones(await solicitar('/opciones'));
      setDatos(vacio()); setSeleccionadas([]); setVista('alta');
    } catch (e) { setError(e.message); }
    finally { setOcupado(false); }
  }

  function campo(nombre, valor) { setDatos(d => ({ ...d, [nombre]: valor })); }
  function cambiarCaracteristica(i, campo, valor) {
    setDatos(d => ({ ...d, caracteristicas: d.caracteristicas.map((c, n) => n === i ? { ...c, [campo]: valor } : c) }));
  }
  function agregar() { setDatos(d => ({ ...d, caracteristicas: [...d.caracteristicas, { idCompetencia: '', ponderacion: '' }] })); }
  function seleccionar(i, marcada) { setSeleccionadas(s => marcada ? [...s, i] : s.filter(n => n !== i)); }
  function quitarSeleccionadas() {
    setDatos(d => ({ ...d, caracteristicas: d.caracteristicas.filter((_, n) => !seleccionadas.includes(n)) }));
    setSeleccionadas([]);
  }
  function volver() { setError(''); setDatos(vacio()); setSeleccionadas([]); setCreado(null); setVista('lista'); }

  async function aceptar(evento) {
    evento.preventDefault();
    if (ocupado) return;
    const sonido = prepararSonido();
    const errores = validar(datos);
    if (errores.length) { setError(errores.join('\n')); sonar(sonido); return; }
    setError(''); setOcupado(true);
    try {
      const puesto = await solicitar('', { method: 'POST', headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ ...datos, codigo: Number(datos.codigo), idEmpresa: Number(datos.idEmpresa),
          caracteristicas: datos.caracteristicas.map(c => ({ idCompetencia: Number(c.idCompetencia), ponderacion: Number(c.ponderacion) })) }) });
      setCreado(puesto); setAltaRealizada(true); setVista('exito'); sonido?.close().catch(() => {});
    } catch (e) { setError(e.message); sonar(sonido); }
    finally { setOcupado(false); }
  }

  return <main className="contenedor gestionar-puestos">
    <header className="cabecera"><h1>{vista === 'lista' ? 'Gestionar puestos' : 'Dar de alta puesto'}</h1></header>
    {error && <p className="panel error error-puesto" role="alert">{error}</p>}
    {vista === 'lista' && <section className="panel">
      <form className="busqueda-catalogo" onSubmit={buscar}>
        <div className="campos">
          {[
            ['codigo', 'Código', 'Seleccione código...'],
            ['nombre', 'Nombre del puesto', 'Seleccione nombre...'],
            ['empresa', 'Empresa', 'Seleccione empresa...']
          ].map(([campo, etiqueta, placeholder]) => <label key={campo}>{etiqueta}
            <select value={filtros[campo]} disabled={ocupado} onChange={e => setFiltros(f => ({ ...f, [campo]: e.target.value }))}>
              <option value="">{placeholder}</option>
              {opcionesUnicas(catalogo, campo).sort((a, b) => a.localeCompare(b, 'es', { numeric: true })).map(valor => <option key={valor} value={valor}>{valor}</option>)}
            </select>
          </label>)}
        </div>
        <div className="acciones acciones-busqueda-catalogo">
          <button type="button" disabled={ocupado} className="principal" onClick={nuevo}>Nuevo</button>
          <button type="submit" disabled={ocupado}>Buscar</button>
        </div>
      </form>
      <h2 className="titulo-resultados-catalogo">Resultado de búsqueda</h2>
      {ocupado ? <p role="status">Cargando…</p> : <div className="tabla-scroll"><table>
        <thead><tr><th className="columna-seleccion" aria-label="Seleccionar puesto"/><th>Código</th><th>Nombre del puesto</th><th>Empresa</th></tr></thead>
        <tbody>{lista.map(p => <tr key={p.codigo} className={puestoSeleccionado === p.codigo ? 'elegida' : undefined}>
          <td className="columna-seleccion"><input type="radio" name="puestoSeleccionado" aria-label={`Seleccionar puesto ${p.codigo}`} checked={puestoSeleccionado === p.codigo} onChange={() => setPuestoSeleccionado(p.codigo)} /></td>
          <td>{p.codigo}</td><td>{p.nombre}</td><td>{p.empresa}</td>
        </tr>)}
          {!lista.length && <tr><td colSpan={4}>{busqueda ? 'No se encontraron puestos.' : 'Seleccione los criterios de búsqueda.'}</td></tr>}
        </tbody>
      </table></div>}
      <div className="acciones acciones-resultados-catalogo">
        <button type="button" disabled>Eliminar</button>
        <button type="button" disabled>Modificar</button>
      </div>
      <div className="acciones pie-catalogo"><Link href="/gestion" className="boton-enlace">Salir</Link></div>
    </section>}
    {vista === 'alta' && opciones && <form className="panel alta-puesto" onSubmit={aceptar} noValidate>
      <fieldset disabled={ocupado}>
        <div className="campos">
          <label>Código<input ref={codigoRef} type="text" inputMode="numeric" maxLength={10} value={datos.codigo} onChange={e => campo('codigo', e.target.value)} /></label>
          <label>Nombre del puesto<input type="text" maxLength={150} value={datos.nombre} onChange={e => campo('nombre', e.target.value.toUpperCase().slice(0, 150))} /></label>
          <label>Empresa<select value={datos.idEmpresa} onChange={e => campo('idEmpresa', e.target.value)}>
            <option value="">Seleccionar empresa</option>{opciones.empresas.map(e => <option key={e.id} value={e.id}>{e.nombre}</option>)}
          </select></label>
        </div>
        <label className="descripcion-puesto">Descripción<textarea rows={4} maxLength={2000} value={datos.descripcion} onChange={e => campo('descripcion', e.target.value.toUpperCase().slice(0, 2000))} /></label>
        <h2 className="titulo-resultados-catalogo">Características del puesto</h2>
        <div className="tabla-scroll"><table>
          <thead><tr><th>Seleccionar</th><th>Competencia</th><th>Ponderación (0 a 10)</th></tr></thead>
          <tbody>{datos.caracteristicas.map((c, i) => <tr key={i}>
            <td><input type="checkbox" aria-label={`Seleccionar característica ${i+1}`} checked={seleccionadas.includes(i)} onChange={e => seleccionar(i, e.target.checked)} /></td>
            <td><select aria-label={`Competencia ${i+1}`} value={c.idCompetencia} onChange={e => cambiarCaracteristica(i, 'idCompetencia', e.target.value)}>
              <option value="">Seleccionar competencia</option>{opciones.competencias.map(op => <option key={op.id} value={op.id}
                disabled={datos.caracteristicas.some((otra, n) => n !== i && otra.idCompetencia === String(op.id))}>{op.nombre}</option>)}
            </select></td>
            <td><input aria-label={`Ponderación ${i+1}`} type="number" min="0" max="10" step="0.01" value={c.ponderacion} onChange={e => cambiarCaracteristica(i, 'ponderacion', e.target.value)} /></td>
          </tr>)}</tbody>
        </table></div>
        <div className="acciones"><button type="button" disabled={datos.caracteristicas.length >= opciones.competencias.length} onClick={agregar}>Agregar competencia</button><button type="button" disabled={!seleccionadas.length} onClick={quitarSeleccionadas}>Quitar seleccionados</button></div>
        <div className="acciones pie-alta-catalogo"><button type="button" onClick={volver}>Salir</button><button type="submit" className="principal">{ocupado ? 'Guardando…' : 'Aceptar'}</button></div>
      </fieldset>
    </form>}
    {vista === 'exito' && creado && <section className="panel" role="status">
      <p>El puesto <strong>{creado.nombre}</strong> se ha creado correctamente. ¿Desea cargar otro?</p>
      <div className="acciones"><button type="button" className="principal" disabled={ocupado} onClick={nuevo}>SI</button><button type="button" disabled={ocupado} onClick={volver}>NO</button></div>
    </section>}
  </main>;
}
