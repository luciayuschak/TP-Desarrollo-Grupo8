'use client';

import { useEffect, useRef, useState } from 'react';
import Link from 'next/link';
import { API, fetchConsultor } from '../autenticacion';
import { validarAlta } from './validacion.mjs';

const BASE = `${API}/api/opciones-respuesta`;
const vacio = () => ({ nombre: '', descripcion: '', opciones: [{ clave: 1, orden: '1', descripcion: '' }, { clave: 2, orden: '2', descripcion: '' }] });

async function solicitar(ruta = '', opciones = {}) {
  const respuesta = await fetchConsultor(`${BASE}${ruta}`, opciones);
  const datos = await respuesta.json().catch(() => ({}));
  if (!respuesta.ok) throw new Error(datos.error || 'No se pudo completar la operación.');
  return datos;
}

export default function GestionarOpcionesRespuesta() {
  const [vista, setVista] = useState('lista');
  const [criterio, setCriterio] = useState('');
  const [busqueda, setBusqueda] = useState(null);
  const [lista, setLista] = useState([]);
  const [seleccionada, setSeleccionada] = useState(null);
  const [datos, setDatos] = useState(vacio);
  const [marcadas, setMarcadas] = useState([]);
  const [creada, setCreada] = useState(null);
  const [error, setError] = useState('');
  const [ocupado, setOcupado] = useState(false);
  const guardando = useRef(false);
  const siguienteClave = useRef(3);
  const nombreRef = useRef(null);
  const dialogoRef = useRef(null);

  useEffect(() => {
    if (vista !== 'lista' || busqueda === null) return;
    let vigente = true;
    setError(''); setOcupado(true); setSeleccionada(null); setLista([]);
    solicitar(`?${new URLSearchParams({ nombre: busqueda.nombre })}`)
      .then(resultado => { if (vigente) setLista(resultado); })
      .catch(e => { if (vigente) setError(e.message); })
      .finally(() => { if (vigente) setOcupado(false); });
    return () => { vigente = false; };
  }, [vista, busqueda]);

  useEffect(() => { if (vista === 'alta' && !creada) nombreRef.current?.focus(); }, [vista, creada]);
  useEffect(() => {
    const dialogo = dialogoRef.current;
    if (creada && dialogo && !dialogo.open) dialogo.showModal();
  }, [creada]);

  function buscar(e) { e.preventDefault(); setBusqueda({ nombre: criterio }); }
  function nuevo() {
    dialogoRef.current?.close();
    setError(''); setDatos(vacio()); setMarcadas([]); setCreada(null); setVista('alta'); siguienteClave.current = 3;
    nombreRef.current?.focus();
  }
  function volver(registrada = false) {
    dialogoRef.current?.close();
    setError(''); setCreada(null); setSeleccionada(null);
    if (registrada && busqueda === null) setBusqueda({ nombre: '' });
    setVista('lista');
  }
  function campo(c, valor) { setDatos(d => ({ ...d, [c]: valor })); }
  function editarAlternativa(clave, c, valor) {
    setDatos(d => ({ ...d, opciones: d.opciones.map(a => a.clave === clave ? { ...a, [c]: valor } : a) }));
  }
  function agregar() {
    const clave = siguienteClave.current++;
    setDatos(d => {
      const ocupados = new Set(d.opciones.map(a => Number(a.orden)));
      let orden = 1;
      while (ocupados.has(orden)) orden++;
      return { ...d, opciones: [...d.opciones, { clave, orden: String(orden), descripcion: '' }] };
    });
  }
  function quitar() {
    setDatos(d => ({ ...d, opciones: d.opciones.filter(a => !marcadas.includes(a.clave)) }));
    setMarcadas([]);
  }

  async function aceptar(e) {
    e.preventDefault();
    if (guardando.current || creada) return;
    const errores = validarAlta(datos);
    if (errores.length) { setError(errores.join('\n')); return; }
    guardando.current = true;
    setError(''); setOcupado(true);
    try {
      const respuesta = await solicitar('', { method: 'POST', headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ nombre: datos.nombre, descripcion: datos.descripcion,
          opciones: datos.opciones.map(a => ({ orden: Number(a.orden), descripcion: a.descripcion })) }) });
      if (busqueda === null) setBusqueda({ nombre: '' });
      setCreada(respuesta);
    } catch (e) { setError(e.message); }
    finally { guardando.current = false; setOcupado(false); }
  }

  return <main className="contenedor gestionar-opciones-respuesta">
    <header className="cabecera"><h1>{vista === 'lista' ? 'Gestionar opciones de respuesta' : 'Dar de alta opción de respuesta'}</h1></header>
    {error && <p className="panel error error-puesto" role="alert">{error}</p>}
    {vista === 'lista' && <section className="panel">
      <form onSubmit={buscar} className="alta-puesto busqueda-catalogo">
        <label>Nombre de la opción de respuesta<input type="text" value={criterio} maxLength={120} placeholder="Ingrese nombre..." onChange={e => setCriterio(e.target.value)} /></label>
        <div className="acciones acciones-busqueda-catalogo">
          <button type="button" className="principal" disabled={ocupado} onClick={nuevo}>Nuevo</button>
          <button type="submit" disabled={ocupado}>Buscar</button>
        </div>
      </form>
      <h2 className="titulo-resultados-catalogo">Resultado de búsqueda</h2>
      {ocupado ? <p role="status">Cargando…</p> : <div className="tabla-scroll"><table>
        <thead><tr><th className="columna-seleccion" aria-label="Seleccionar opción"/><th>Nombre</th><th>Descripción</th></tr></thead>
        <tbody>{lista.map(o => <tr key={o.id} className={seleccionada === o.id ? 'elegida' : undefined}>
          <td className="columna-seleccion"><input type="radio" name="opcionSeleccionada" aria-label={`Seleccionar ${o.nombre}`} checked={seleccionada === o.id} onChange={() => setSeleccionada(o.id)} /></td>
          <td>{o.nombre}</td><td>{o.descripcion}</td>
        </tr>)}
        {!lista.length && <tr><td colSpan={3}>{busqueda === null ? ' ' : 'No se encontraron opciones de respuesta.'}</td></tr>}</tbody>
      </table></div>}
      <div className="acciones acciones-resultados-catalogo">
        <button type="button" disabled>Eliminar</button><button type="button" disabled>Modificar</button>
      </div>
      <div className="acciones pie-catalogo"><Link href="/gestion" className="boton-enlace">Salir</Link></div>
    </section>}
    {vista === 'alta' && <form className="panel alta-puesto" onSubmit={aceptar} noValidate>
      <fieldset disabled={ocupado || !!creada}>
        <label>Nombre *<input ref={nombreRef} type="text" maxLength={120} value={datos.nombre} onChange={e => campo('nombre', e.target.value.toUpperCase())} /></label>
        <label className="descripcion-puesto">Descripción *<textarea rows={4} value={datos.descripcion} onChange={e => campo('descripcion', e.target.value.toUpperCase())} /></label>
        <h2 className="titulo-resultados-catalogo">Lista de opciones</h2>
        <div className="tabla-scroll"><table className="tabla-alternativas-cu29">
          <thead><tr><th className="columna-seleccion" aria-label="Seleccionar alternativa"/><th>Orden de visualización</th><th>Descripción</th></tr></thead>
          <tbody>{datos.opciones.map((a, i) => <tr key={a.clave} className={marcadas.includes(a.clave) ? 'elegida' : undefined}>
            <td className="columna-seleccion"><input type="checkbox" aria-label={`Seleccionar alternativa ${i + 1}`} checked={marcadas.includes(a.clave)} onChange={e => setMarcadas(m => e.target.checked ? [...m, a.clave] : m.filter(c => c !== a.clave))} /></td>
            <td><input className="orden-cu29" type="text" inputMode="numeric" aria-label={`Orden de alternativa ${i + 1}`} value={a.orden} onChange={e => editarAlternativa(a.clave, 'orden', e.target.value)} /></td>
            <td><input type="text" maxLength={200} aria-label={`Descripción de alternativa ${i + 1}`} value={a.descripcion} onChange={e => editarAlternativa(a.clave, 'descripcion', e.target.value.toUpperCase())} /></td>
          </tr>)}
          {!datos.opciones.length && <tr><td colSpan={3}>No hay alternativas cargadas.</td></tr>}</tbody>
        </table></div>
        <div className="acciones acciones-alternativas-cu29"><button type="button" onClick={agregar}>Agregar opción</button><button type="button" disabled={!marcadas.length} onClick={quitar}>Quitar seleccionados</button></div>
        <div className="acciones pie-alta-catalogo"><button type="button" onClick={() => volver()}>Cancelar</button><button type="submit" className="principal">{ocupado ? 'Guardando…' : 'Aceptar'}</button></div>
      </fieldset>
    </form>}
    {creada && <dialog ref={dialogoRef} className="dialogo-pregunta" onCancel={e => { e.preventDefault(); volver(true); }} aria-labelledby="titulo-exito-cu29">
      <h2 id="titulo-exito-cu29">Operación exitosa</h2>
      <p>La opción <strong>{creada.nombre}</strong> se ha creado correctamente. ¿Desea cargar otra?</p>
      <div className="acciones"><button type="button" onClick={() => volver(true)}>NO</button><button type="button" className="principal" onClick={nuevo}>SI</button></div>
    </dialog>}
  </main>;
}
