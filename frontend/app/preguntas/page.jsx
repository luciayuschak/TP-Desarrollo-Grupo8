'use client';

import { fetchConsultor } from '../autenticacion';

import { useEffect, useRef, useState } from 'react';
import EditorPregunta from './EditorPregunta';
import Link from 'next/link';

const URL_API = process.env.NEXT_PUBLIC_API_URL || 'http://localhost:8080';

async function cargar(url, opciones = {}) {
  const respuesta = await fetchConsultor(url, { cache: 'no-store', ...opciones });
  const datos = await respuesta.json().catch(() => ({}));
  if (!respuesta.ok) throw new Error(datos.error || `Error del servidor (${respuesta.status}).`);
  return datos;
}

export default function PaginaPreguntas() {
  const [competencia, setCompetencia] = useState('');
  const [factor, setFactor] = useState('');
  const [nombrePregunta, setNombrePregunta] = useState('');
  const [opcionesCompetencia, setOpcionesCompetencia] = useState([]);
  const [opcionesFactor, setOpcionesFactor] = useState([]);
  const [cargandoOpciones, setCargandoOpciones] = useState(true);
  const [cargandoFactores, setCargandoFactores] = useState(true);
  const [preguntas, setPreguntas] = useState([]);
  const [seleccionada, setSeleccionada] = useState(null);
  const [error, setError] = useState('');
  const [cargando, setCargando] = useState(false);
  const [busquedaRealizada, setBusquedaRealizada] = useState(false);
  const [editando, setEditando] = useState(null);
  const [confirmacion, setConfirmacion] = useState(null);
  const [mensajeBaja, setMensajeBaja] = useState('');
  const [errorBaja, setErrorBaja] = useState('');
  const [eliminando, setEliminando] = useState(false);
  const ultimaBusqueda = useRef('');
  const dialogo = useRef(null);

  useEffect(() => {
    if (confirmacion && !dialogo.current?.open) dialogo.current?.showModal();
  }, [confirmacion]);

  useEffect(() => {
    if (mensajeBaja && !eliminando) dialogo.current?.querySelector('button')?.focus();
  }, [mensajeBaja, eliminando]);

  useEffect(() => {
    let vigente = true;
    cargar(`${URL_API}/api/preguntas/opciones/competencias`)
      .then(datos => { if (vigente) setOpcionesCompetencia(datos); })
      .catch(e => { if (vigente) setError(`No se pudieron cargar las competencias: ${e.message}`); })
      .finally(() => { if (vigente) setCargandoOpciones(false); });
    return () => { vigente = false; };
  }, []);

  useEffect(() => {
    let vigente = true;
    setCargandoFactores(true);
    const filtros = competencia ? `?competencia=${encodeURIComponent(competencia)}` : '';
    cargar(`${URL_API}/api/preguntas/opciones/factores${filtros}`)
      .then(datos => { if (vigente) setOpcionesFactor(datos); })
      .catch(e => { if (vigente) setError(`No se pudieron cargar los factores: ${e.message}`); })
      .finally(() => { if (vigente) setCargandoFactores(false); });
    return () => { vigente = false; };
  }, [competencia]);

  async function buscar(evento) {
    evento.preventDefault();
    setError('');
    if (![competencia, factor, nombrePregunta].some(valor => valor.trim())) {
      setError('Ingresá al menos un criterio de búsqueda.');
      return;
    }
    const parametros = new URLSearchParams();
    if (competencia) parametros.set('competencia', competencia);
    if (factor) parametros.set('factor', factor);
    if (nombrePregunta.trim()) parametros.set('nombrePregunta', nombrePregunta.trim());
    setCargando(true);
    setSeleccionada(null);
    setBusquedaRealizada(false);
    try {
      const resultado = await cargar(`${URL_API}/api/preguntas?${parametros}`);
      ultimaBusqueda.current = parametros.toString();
      setPreguntas(resultado);
      setBusquedaRealizada(true);
    } catch (e) {
      setPreguntas([]);
      setError(e.message || 'No se pudo consultar el backend.');
    } finally {
      setCargando(false);
    }
  }

  function cancelar() {
    setCompetencia('');
    setFactor('');
    setNombrePregunta('');
    setPreguntas([]);
    setSeleccionada(null);
    setError('');
    setBusquedaRealizada(false);
    ultimaBusqueda.current = '';
  }

  async function actualizarGrilla() {
    setSeleccionada(null);
    if (!ultimaBusqueda.current) return;
    setCargando(true);
    try {
      setPreguntas(await cargar(`${URL_API}/api/preguntas?${ultimaBusqueda.current}`));
    } catch (e) { setPreguntas([]); setError(e.message); }
    finally { setCargando(false); }
  }

  function solicitarBaja() {
    const pregunta = preguntas.find(p => p.idPregunta === seleccionada);
    if (!pregunta) { setError('Seleccione una pregunta.'); return; }
    setErrorBaja(''); setMensajeBaja(''); setConfirmacion(pregunta);
  }

  function cerrarBaja() {
    if (eliminando) return;
    dialogo.current?.close(); setConfirmacion(null); setMensajeBaja(''); setErrorBaja('');
  }

  async function eliminar() {
    if (!confirmacion || eliminando || mensajeBaja) return;
    setEliminando(true); setErrorBaja('');
    try {
      const respuesta = await cargar(`${URL_API}/api/preguntas/${confirmacion.idPregunta}`, { method: 'DELETE' });
      setMensajeBaja(respuesta.mensaje);
      setPreguntas(actual => actual.filter(p => p.idPregunta !== confirmacion.idPregunta));
      await actualizarGrilla();
    } catch (e) { setErrorBaja(e.message); }
    finally { setEliminando(false); }
  }

  if (editando !== null) return <EditorPregunta id={editando} volver={actualizada => {
    setEditando(null);
    if (actualizada) actualizarGrilla();
  }}/>;

  return (
    <main className="contenedor">
      <header className="cabecera">
        <h1>Gestionar preguntas</h1>
      </header>

      <section className="panel">
        <form className="busqueda-catalogo" onSubmit={buscar} aria-label="Criterios de búsqueda">
          <div className="campos">
            <label>Competencia
              <select value={competencia} disabled={cargandoOpciones} onChange={e => {
                setCompetencia(e.target.value);
                setFactor('');
              }}>
                <option value="">Seleccionar competencia (opcional)</option>
                {opcionesCompetencia.map(op => <option key={op} value={op}>{op}</option>)}
              </select>
            </label>
            <label>Factor
              <select value={factor} disabled={cargandoFactores} onChange={e => setFactor(e.target.value)}>
                <option value="">Seleccionar factor (opcional)</option>
                {opcionesFactor.map(op => <option key={op} value={op}>{op}</option>)}
              </select>
            </label>
            <label>Nombre de pregunta
              <input maxLength={40} value={nombrePregunta} onChange={e => setNombrePregunta(e.target.value)} placeholder="Ej.: J1" />
            </label>
          </div>
          <div className="acciones acciones-busqueda-catalogo">
            <button type="button" onClick={cancelar} disabled={cargando}>Limpiar</button>
            <Link className="boton-enlace principal" href="/preguntas/nueva">Nuevo</Link>
            <button type="submit" disabled={cargando}>{cargando ? 'Buscando…' : 'Buscar'}</button>
          </div>
          {error && <p className="error" role="alert">{error}</p>}
        </form>
        <h2 id="resultados" className="titulo-resultados-catalogo">Resultado de búsqueda</h2>
        <div className="tabla-scroll">
          <table aria-labelledby="resultados">
            <thead><tr><th className="columna-seleccion" aria-label="Seleccionar pregunta"/><th>Competencia</th><th>Factor</th><th>Pregunta</th></tr></thead>
            <tbody>
              {preguntas.map(p => (
                <tr key={p.idPregunta} className={seleccionada === p.idPregunta ? 'elegida' : ''}>
                  <td className="columna-seleccion"><input type="radio" name="seleccion" aria-label={`Seleccionar pregunta ${p.idPregunta}`} checked={seleccionada === p.idPregunta} disabled={cargando} onChange={() => setSeleccionada(p.idPregunta)} /></td>
                  <td>{p.competencia}</td>
                  <td>{p.factor}</td>
                  <td>{p.pregunta}</td>
                </tr>
              ))}
              {!preguntas.length && <tr><td colSpan={4}>{cargando ? 'Buscando…' : busquedaRealizada ? 'No se encontraron preguntas.' : 'Seleccione los criterios de búsqueda.'}</td></tr>}
            </tbody>
          </table>
        </div>
        <div className="acciones acciones-resultados-catalogo">
          <button type="button" disabled={cargando || seleccionada === null} onClick={solicitarBaja}>Eliminar</button>
          <button type="button" disabled={cargando || seleccionada === null} onClick={() => { setError(''); setEditando(seleccionada); }}>Modificar</button>
        </div>
        <div className="acciones pie-catalogo"><Link href="/gestion" className="boton-enlace">Salir</Link></div>
      </section>
      <dialog ref={dialogo} className="dialogo-pregunta" aria-labelledby="titulo-baja"
        onCancel={e => { e.preventDefault(); cerrarBaja(); }}
        onKeyDown={e => { if (mensajeBaja && !eliminando) { e.preventDefault(); cerrarBaja(); } }}>
        <h2 id="titulo-baja">{mensajeBaja ? 'Pregunta eliminada' : 'Advertencia'}</h2>
        <p>{mensajeBaja || `Los datos de la pregunta ${confirmacion?.nombrePregunta || ''} serán eliminados del sistema.`}</p>
        {errorBaja && <p className="error" role="alert">{errorBaja}</p>}
        <div className="acciones pie-alta-catalogo">
          {mensajeBaja ? <button type="button" className="principal" disabled={eliminando} onClick={cerrarBaja}>Aceptar</button> : <>
            <button type="button" autoFocus disabled={eliminando} onClick={cerrarBaja}>Cancelar</button>
            <button type="button" className="principal" disabled={eliminando} onClick={eliminar}>{eliminando ? 'Eliminando...' : 'Eliminar'}</button>
          </>}
        </div>
      </dialog>
    </main>
  );
}
