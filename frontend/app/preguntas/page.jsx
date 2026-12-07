'use client';

import { fetchConsultor } from '../autenticacion';

import { useEffect, useState } from 'react';
import Link from 'next/link';

const URL_API = process.env.NEXT_PUBLIC_API_URL || 'http://localhost:8080';

async function cargar(url) {
  const respuesta = await fetchConsultor(url, { cache: 'no-store' });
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
  }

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
          <button type="button" disabled>Eliminar</button>
          <button type="button" disabled>Modificar</button>
        </div>
        <div className="acciones pie-catalogo"><Link href="/gestion" className="boton-enlace">Salir</Link></div>
      </section>
    </main>
  );
}
