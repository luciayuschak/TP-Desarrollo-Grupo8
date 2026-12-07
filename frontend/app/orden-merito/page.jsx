'use client';

import { fetchConsultor } from '../autenticacion';

import { useEffect, useState } from 'react';
import Link from 'next/link';

const formatearPuntaje = n => n.toLocaleString('es-AR', { maximumFractionDigits: 2 });

const API = process.env.NEXT_PUBLIC_API_URL || 'http://localhost:8080';
const estadosPendientes = [
  ['EN_PROCESO', 'En proceso'],
  ['INCOMPLETO', 'Incompletos'],
  ['ACTIVO', 'Activos'],
  ['SIN_CONTESTAR', 'Sin contestar'],
  ['SIN_CUESTIONARIO', 'Sin cuestionario registrado'],
];
const secciones = [
  { clave: 'ORDEN_MERITO', titulo: 'Desempeño de candidatos aprobados por evaluación', clase: 'aprobados' },
  { clave: 'PENDIENTES', titulo: 'Candidatos con cuestionarios no completos por evaluación', clase: 'pendientes' },
  { clave: 'NO_ALCANZA_MINIMOS', titulo: 'Desempeño de candidatos desaprobados por evaluación', clase: 'desaprobados' },
];

function fecha(valor) {
  if (!valor) return '—';
  const [dia, hora = ''] = valor.split('T');
  const [anio, mes, fechaDia] = dia.split('-');
  return `${fechaDia}/${mes}/${anio}${hora ? ` ${hora.slice(0, 5)}` : ''}`;
}

async function cargar(url, opciones) {
  const respuesta = await fetchConsultor(url, { cache: 'no-store', ...opciones });
  const datos = await respuesta.json().catch(() => ({}));
  if (!respuesta.ok) throw new Error(datos.error || `Error (${respuesta.status}).`);
  return datos;
}

function TablaCandidatos({ candidatos, grupo }) {
  const orden = grupo === 'ORDEN_MERITO';
  const completo = grupo !== 'PENDIENTES';
  return <div className="tabla-scroll">
    <table>
      <thead><tr>
        {orden && <th>Posición</th>}
        <th>Tipo documento</th><th>Documento</th><th>Apellido</th><th>Nombre</th>
        {completo && <th>Puntaje total (obtenido / máximo)</th>}
        <th>Fecha inicio</th><th>{completo ? 'Fecha fin' : 'Último ingreso'}</th>
        <th>Accesos</th>
      </tr></thead>
      <tbody>{candidatos.map((c, i) => <tr key={`${c.idEvaluacion}-${c.nroCandidato}-${c.estadoCuestionario}`}>
        {orden && <td>{i + 1}</td>}
        <td>{c.tipoDocumento}</td><td>{c.documento}</td><td>{c.apellido}</td><td>{c.nombre}</td>
        {completo && <td>{c.puntajeObtenido == null ? '—' : `${formatearPuntaje(c.puntajeObtenido)} / ${c.puntajeMaximo == null ? 'N/D' : formatearPuntaje(c.puntajeMaximo)}`}</td>}
        <td>{fecha(c.fechaInicio)}</td>
        <td>{fecha(completo ? c.fechaFin : c.fechaUltimoIngreso)}</td>
        <td>{c.cantidadAccesos ?? '—'}</td>
      </tr>)}</tbody>
    </table>
  </div>;
}

function ReporteMerito({ reporte }) {
  const tieneCandidatos = reporte.candidatos.length > 0;
  return <section className="panel reporte-merito" aria-label="Reporte del orden de mérito">
    <div className="cabecera-reporte">
      <div>
        <p className="eyebrow">ORDEN DE MÉRITO</p>
        <h2>{reporte.puesto.nombre}</h2>
        <p><strong>Función / Puesto:</strong> {reporte.puesto.nombre} (código {reporte.puesto.codigo})</p>
        <p><strong>Empresa:</strong> {reporte.puesto.empresa}</p>
        <p><strong>Emitido por:</strong> {reporte.emitidoPor} · <strong>Fecha de emisión:</strong> {fecha(reporte.fechaEmision)}</p>
        <p className="atenuado">Evaluaciones seleccionadas: {reporte.evaluaciones.map(e => e.nombre).join(', ')}</p>
      </div>
      <button type="button" className="principal no-imprimir" onClick={() => window.print()}>Imprimir</button>
    </div>
    {!tieneCandidatos && <p className="error no-imprimir" role="alert">No hay candidatos asociados a las evaluaciones seleccionadas.</p>}
    {secciones.map(seccion => {
      const enSeccion = reporte.candidatos.filter(c => seccion.clave === 'PENDIENTES'
        ? estadosPendientes.some(([estado]) => c.grupo === estado)
        : c.grupo === seccion.clave);
      if (enSeccion.length === 0) return null;
      return <section key={seccion.clave} className={`grupo-reporte ${seccion.clase}`}>
        <h3>{seccion.titulo} ({enSeccion.length})</h3>
        {reporte.evaluaciones.map(e => {
          const filas = enSeccion.filter(c => c.idEvaluacion === e.idEvaluacion);
          if (filas.length === 0) return null;
          const puntajesOrdenados = [...filas].sort((a, b) =>
            (b.puntajeObtenido ?? -Infinity) - (a.puntajeObtenido ?? -Infinity)
            || a.apellido.localeCompare(b.apellido, 'es'));
          return <div className="bloque-evaluacion" key={e.idEvaluacion}>
            <h4>Evaluación: {e.nombre} (ID {e.idEvaluacion})</h4>
            {e.descripcion && <p>Descripción: {e.descripcion}</p>}
            <p>Inicio: {fecha(e.fechaInicio)} · Fin: {fecha(e.fechaFin)}</p>
            {seccion.clave !== 'PENDIENTES' && <TablaCandidatos
              candidatos={puntajesOrdenados} grupo={seccion.clave} />}
            {seccion.clave === 'PENDIENTES' && estadosPendientes.map(([clave, titulo]) => {
              const pendientes = filas.filter(c => c.grupo === clave);
              return pendientes.length > 0 && <div className="bloque-estado" key={clave}>
                <h5>{titulo} ({pendientes.length})</h5>
                <TablaCandidatos candidatos={pendientes} grupo="PENDIENTES" />
              </div>;
            })}
          </div>;
        })}
      </section>;
    })}
  </section>;
}

export default function OrdenMerito() {
  const [codigo, setCodigo] = useState('');
  const [nombre, setNombre] = useState('');
  const [empresa, setEmpresa] = useState('');
  const [opcionesPuestos, setOpcionesPuestos] = useState([]);
  const [cargandoOpciones, setCargandoOpciones] = useState(true);
  const [puestos, setPuestos] = useState([]);
  const [puesto, setPuesto] = useState(null);
  const [evaluaciones, setEvaluaciones] = useState([]);
  const [todas, setTodas] = useState(false);
  const [seleccion, setSeleccion] = useState([]);
  const [emitidoPor, setEmitidoPor] = useState('');
  const [reporte, setReporte] = useState(null);
  const [error, setError] = useState('');
  const [cargando, setCargando] = useState(false);

  useEffect(() => {
    let vigente = true;
    cargar(`${API}/api/orden-merito/opciones/puestos`)
      .then(datos => { if (vigente) setOpcionesPuestos(datos); })
      .catch(e => { if (vigente) setError(`No se pudieron cargar los puestos: ${e.message}`); })
      .finally(() => { if (vigente) setCargandoOpciones(false); });
    return () => { vigente = false; };
  }, []);

  const codigos = [...new Set(opcionesPuestos.map(p => p.codigo))].sort((a, b) => a - b);
  const nombres = [...new Set(opcionesPuestos.map(p => p.nombre))].sort((a, b) => a.localeCompare(b, 'es'));
  const empresas = [...new Set(opcionesPuestos.map(p => p.empresa))].sort((a, b) => a.localeCompare(b, 'es'));

  function limpiar() {
    setCodigo(''); setNombre(''); setEmpresa(''); setPuestos([]);
    setPuesto(null); setEvaluaciones([]); setTodas(false); setSeleccion([]);
    setReporte(null); setError('');
  }

  async function buscar(evento) {
    evento.preventDefault(); setError(''); setReporte(null);
    setPuesto(null); setEvaluaciones([]); setSeleccion([]); setTodas(false);
    if (![codigo, nombre, empresa].some(v => v.trim())) {
      setError('Seleccioná al menos un criterio de búsqueda.'); return;
    }
    const filtros = new URLSearchParams();
    if (codigo) filtros.set('codigo', codigo);
    if (nombre) filtros.set('nombre', nombre);
    if (empresa) filtros.set('empresa', empresa);
    setCargando(true);
    try {
      setPuestos(await cargar(`${API}/api/orden-merito/puestos?${filtros}`));
    } catch (e) {
      setError(e.message); setPuestos([]);
    } finally { setCargando(false); }
  }

  async function elegirPuesto(p) {
    setPuesto(p); setEvaluaciones([]); setTodas(false); setSeleccion([]);
    setReporte(null); setError(''); setCargando(true);
    try {
      const datos = await cargar(`${API}/api/orden-merito/puestos/${p.codigo}/evaluaciones`);
      setEvaluaciones(datos);
      if (datos.length === 0) setError('El puesto seleccionado no posee evaluaciones. Elegí otro puesto.');
    } catch (e) { setError(e.message); } finally { setCargando(false); }
  }

  function alternar(id) {
    const nuevos = seleccion.includes(id) ? seleccion.filter(i => i !== id) : [...seleccion, id];
    setSeleccion(nuevos);
    setTodas(nuevos.length === evaluaciones.length);
    setReporte(null);
  }

  function alternarTodas(marcar) {
    setTodas(marcar);
    setSeleccion(marcar ? evaluaciones.map(e => e.idEvaluacion) : []);
    setReporte(null);
  }

  async function emitir() {
    setError(''); setReporte(null);
    if (!puesto) { setError('Seleccioná un puesto.'); return; }
    if (seleccion.length === 0) {
      setError('Seleccioná al menos una evaluación.'); return;
    }
    setCargando(true);
    try {
      const datos = await cargar(`${API}/api/orden-merito/emitir`, {
        method: 'POST', headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ codigoPuesto: puesto.codigo, todas,
          idsEvaluacion: seleccion, emitidoPor: emitidoPor.trim() }),
      });
      setReporte(datos);
    } catch (e) { setError(e.message); } finally { setCargando(false); }
  }

  return <main className="contenedor orden-merito">
    <header className="cabecera no-imprimir">
      <h1>Emitir orden de mérito</h1>
      <Link href="/" className="boton-enlace">Volver al menú principal</Link>
    </header>

    <section className="panel no-imprimir">
      <h2>Criterios de búsqueda del puesto</h2>
      <form onSubmit={buscar}>
        <div className="campos">
          <label>Código
            <select value={codigo} disabled={cargandoOpciones} onChange={e => setCodigo(e.target.value)}>
              <option value="">Seleccionar código (opcional)</option>
              {codigos.map(c => <option key={c} value={String(c)}>{c}</option>)}
            </select>
          </label>
          <label>Nombre del puesto
            <select value={nombre} disabled={cargandoOpciones} onChange={e => setNombre(e.target.value)}>
              <option value="">Seleccionar puesto (opcional)</option>
              {nombres.map(n => <option key={n} value={n}>{n}</option>)}
            </select>
          </label>
          <label>Empresa
            <select value={empresa} disabled={cargandoOpciones} onChange={e => setEmpresa(e.target.value)}>
              <option value="">Seleccionar empresa (opcional)</option>
              {empresas.map(e => <option key={e} value={e}>{e}</option>)}
            </select>
          </label>
        </div>
        <div className="acciones">
          <button className="principal" disabled={cargando || cargandoOpciones} type="submit">Buscar</button>
          <button type="button" onClick={limpiar}>Limpiar</button>
          <Link href="/" className="boton-enlace">Salir</Link>
        </div>
      </form>
    </section>

    <section className="panel no-imprimir">
      <h2>Resultado de búsqueda</h2>
      <div className="tabla-scroll"><table>
        <thead><tr><th>Elegir</th><th>Código</th><th>Puesto</th><th>Empresa</th><th>Candidatos</th><th>Evaluaciones completas</th></tr></thead>
        <tbody>{puestos.map(p => <tr key={p.codigo} className={puesto?.codigo === p.codigo ? 'elegida' : ''}>
          <td><input type="radio" name="puesto" aria-label={`Seleccionar puesto ${p.codigo}`} checked={puesto?.codigo === p.codigo} onChange={() => elegirPuesto(p)} disabled={cargando} /></td>
          <td>{p.codigo}</td><td>{p.nombre}</td><td>{p.empresa}</td>
          <td>{p.candidatos}</td><td>{p.evaluacionesCompletas}</td>
        </tr>)}</tbody>
      </table></div>
    </section>

    {puesto && evaluaciones.length > 0 && <section className="panel no-imprimir">
      <h2>Seleccionar evaluaciones · {puesto.nombre}</h2>
      <div className="lista-evaluaciones">
        <label className="opcion"><input type="checkbox" checked={todas}
          onChange={e => alternarTodas(e.target.checked)} /> Seleccionar todas</label>
        {evaluaciones.map(e => <label className="opcion" key={e.idEvaluacion}>
          <input type="checkbox" checked={seleccion.includes(e.idEvaluacion)}
            onChange={() => alternar(e.idEvaluacion)} /> {e.nombre} (ID {e.idEvaluacion}{e.fechaInicio ? ` · ${fecha(e.fechaInicio)}` : ''})
        </label>)}
      </div>
      <label className="campo-emisor">Emitido por (nombre del consultor)
        <input value={emitidoPor} onChange={e => setEmitidoPor(e.target.value)} placeholder="Opcional" />
      </label>
      <div className="acciones">
        <button type="button" className="principal" disabled={cargando} onClick={emitir}>Emitir orden de mérito</button>
        <button type="button" onClick={() => { setPuesto(null); setEvaluaciones([]); setReporte(null); }}>Volver</button>
      </div>
    </section>}

    {error && <p className="error no-imprimir" role="alert">{error}</p>}
    {reporte && <ReporteMerito reporte={reporte} />}
  </main>;
}
