'use client';

import { fetchConsultor } from '../autenticacion';

import { useEffect, useMemo, useRef, useState } from 'react';

const API = process.env.NEXT_PUBLIC_API_URL || 'http://localhost:8080';
const BASE = `${API}/api/evaluar-candidatos`;
const comparador = new Intl.Collator('es', { sensitivity: 'base', numeric: true });
const ordenar = lista => [...lista].sort((a, b) =>
  comparador.compare(a.apellido, b.apellido) || comparador.compare(a.nombre, b.nombre) || a.nroCandidato - b.nroCandidato);

async function solicitar(ruta, opciones = {}) {
  const respuesta = await fetchConsultor(`${BASE}${ruta}`, { cache: 'no-store', ...opciones });
  if (!respuesta.ok) {
    const cuerpo = await respuesta.json().catch(() => ({}));
    throw new Error(cuerpo.error || `No se pudo completar la operacion (HTTP ${respuesta.status}).`);
  }
  return respuesta.json();
}

async function enviar(ruta, datos) {
  return solicitar(ruta, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(datos)
  });
}

function TablaCandidatos({ candidatos, seleccionados, cambiar, titulo }) {
  return <>
    <h3>{titulo} ({candidatos.length})</h3>
    <div className="tabla-scroll">
        <table>
          <thead><tr><th>Seleccionar</th><th>Apellido</th><th>Nombre</th><th>Nro. candidato</th></tr></thead>
          <tbody>{ordenar(candidatos).map(c =>
            <tr key={c.nroCandidato} className={seleccionados.includes(c.nroCandidato) ? 'elegida' : ''}>
              <td><input type="checkbox" aria-label={`Seleccionar ${c.apellido}, ${c.nombre}`}
                checked={seleccionados.includes(c.nroCandidato)}
                onChange={e => cambiar(c.nroCandidato, e.target.checked)} /></td>
              <td>{c.apellido}</td><td>{c.nombre}</td><td>{c.nroCandidato}</td>
            </tr>)}</tbody>
        </table>
    </div>
  </>;
}

export default function EvaluarCandidatos() {
  const [paso, setPaso] = useState(1);
  const [apellido, setApellido] = useState('');
  const [nombre, setNombre] = useState('');
  const [numero, setNumero] = useState('');
  const [resultados, setResultados] = useState([]);
  const [seleccionBusqueda, setSeleccionBusqueda] = useState([]);
  const [elegidos, setElegidos] = useState([]);
  const [seleccionQuitar, setSeleccionQuitar] = useState([]);
  const [puestos, setPuestos] = useState([]);
  const [empresa, setEmpresa] = useState('');
  const [codigoPuesto, setCodigoPuesto] = useState('');
  const [detalle, setDetalle] = useState(null);
  const [preparacion, setPreparacion] = useState(null);
  const [confirmacion, setConfirmacion] = useState(null);
  const [nombreEvaluacion, setNombreEvaluacion] = useState('');
  const [descripcionEvaluacion, setDescripcionEvaluacion] = useState('');
  const [cargando, setCargando] = useState(false);
  const [error, setError] = useState('');
  const mensajeRef = useRef(null);

  useEffect(() => {
    if (error) mensajeRef.current?.scrollIntoView({ block: 'nearest' });
  }, [error]);

  const listaPuestos = useMemo(() => puestos.filter(p => !empresa || p.empresa === empresa), [puestos, empresa]);
  const empresas = useMemo(() => [...new Set(puestos.map(p => p.empresa))].sort(comparador.compare), [puestos]);

  useEffect(() => {
    setError('');
    if (!codigoPuesto) { setDetalle(null); return; }
    let vigente = true;
    solicitar(`/puestos/${codigoPuesto}`)
      .then(datos => { if (vigente) setDetalle(datos); })
      .catch(e => { if (vigente) setError(e.message); });
    return () => { vigente = false; };
  }, [codigoPuesto]);

  function marcar(anterior, id, marcado) {
    return marcado ? [...new Set([...anterior, id])] : anterior.filter(n => n !== id);
  }
  function cambiarBusqueda(id, marcado) { setSeleccionBusqueda(v => marcar(v, id, marcado)); }
  function cambiarQuitar(id, marcado) { setSeleccionQuitar(v => marcar(v, id, marcado)); }

  async function buscar(evento) {
    evento.preventDefault(); setError('');
    if (!apellido.trim() && !nombre.trim() && !numero.trim()) {
      setError('Completa apellido, nombre o numero de candidato.'); return;
    }
    if (numero.trim() && (!/^\d+$/.test(numero.trim()) || Number(numero) < 1)) {
      setError('El numero de candidato debe ser un entero positivo.'); return;
    }
    const params = new URLSearchParams();
    if (apellido.trim()) params.set('apellido', apellido.trim().toUpperCase());
    if (nombre.trim()) params.set('nombre', nombre.trim().toUpperCase());
    if (numero.trim()) params.set('nroCandidato', numero.trim());
    setCargando(true);
    try {
      const lista = await solicitar(`/candidatos?${params}`);
      setResultados(lista); setSeleccionBusqueda([]);
    } catch (e) { setResultados([]); setError(e.message); }
    finally { setCargando(false); }
  }

  function agregar() {
    setError('');
    if (!seleccionBusqueda.length) { setError('Selecciona uno o mas candidatos para agregar.'); return; }
    const agregados = resultados.filter(c => seleccionBusqueda.includes(c.nroCandidato));
    setElegidos(anteriores => ordenar([...anteriores, ...agregados]
      .filter((c, i, total) => total.findIndex(x => x.nroCandidato === c.nroCandidato) === i)));
    setSeleccionBusqueda([]);
  }

  function quitar() {
    setError('');
    if (!seleccionQuitar.length) { setError('Selecciona uno o mas candidatos para quitar.'); return; }
    setElegidos(lista => lista.filter(c => !seleccionQuitar.includes(c.nroCandidato)));
    setSeleccionQuitar([]);
  }

  async function irAPuesto() {
    setError('');
    if (!elegidos.length) { setError('Selecciona al menos un candidato.'); return; }
    setCargando(true);
    try {
      await enviar('/verificar-candidatos', { candidatos: elegidos });
      setPuestos(await solicitar('/puestos'));
      setPaso(2);
    } catch (e) { setError(e.message); }
    finally { setCargando(false); }
  }

  async function preparar() {
    setError('');
    if (!codigoPuesto) { setError('Selecciona una funcion o puesto.'); return; }
    if (!detalle) { setError('Todavia no se cargo el detalle del puesto.'); return; }
    const invalidas = detalle.competencias.filter(c => !c.evaluable).map(c => c.nombre);
    if (!detalle.competencias.length || invalidas.length) {
      setError(`Este puesto no puede evaluarse. Competencias sin al menos un factor con dos preguntas validas: ${invalidas.join(', ') || 'no hay competencias'}.`);
      return;
    }
    setCargando(true);
    try {
      const datos = await enviar('/preparar', { codigoPuesto: Number(codigoPuesto), candidatos: elegidos });
      setPreparacion(datos); setNombreEvaluacion(''); setPaso(3);
    } catch (e) { setError(e.message); }
    finally { setCargando(false); }
  }

  async function finalizar() {
    setError('');
    const nombre = nombreEvaluacion.trim();
    if (!nombre) { setError('El nombre de la evaluación es obligatorio.'); return; }
    setCargando(true);
    try {
      const resultado = await enviar('/finalizar', {
        codigoPuesto: preparacion.puesto.codigo,
        candidatos: preparacion.candidatos,
        nombre, descripcion: descripcionEvaluacion
      });
      setConfirmacion(resultado);
      setPreparacion(null);
      setPaso(4);
    } catch (e) { setError(e.message); }
    finally { setCargando(false); }
  }

  async function exportar() {
    setError(''); setCargando(true);
    try {
      const previsto = `${new Date().toLocaleString('sv-SE').slice(0, 16).replace(' ', '-').replace(':', '-')}-${confirmacion.puesto.normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/[\\/:*?"<>|\x00-\x1f]+/g, '_').trim().slice(0, 70)}.xls`;
      let destino = null;
      if (typeof window.showSaveFilePicker === 'function') {
        try {
          destino = await window.showSaveFilePicker({ suggestedName: previsto,
            types: [{ description: 'Excel 97-2003', accept: { 'application/vnd.ms-excel': ['.xls'] } }] });
        } catch (e) {
          if (e.name === 'AbortError') return;
          if (e.name !== 'SecurityError' && e.name !== 'NotAllowedError') throw e;
        }
      }
      const respuesta = await fetchConsultor(`${BASE}/exportar`, {
        method: 'POST', headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(confirmacion)
      });
      if (!respuesta.ok) {
        const cuerpo = await respuesta.json().catch(() => ({}));
        throw new Error(cuerpo.error || 'No se pudo generar el archivo Excel.');
      }
      const archivo = await respuesta.blob();
      const nombreServidor = respuesta.headers.get('Content-Disposition')?.match(/filename="?([^";]+)"?/i)?.[1];
      const nombreArchivo = nombreServidor || previsto;
      if (destino) {
        const escritura = await destino.createWritable();
        await escritura.write(archivo); await escritura.close();
      } else {
        const enlace = document.createElement('a');
        const url = URL.createObjectURL(archivo);
        enlace.href = url; enlace.download = nombreArchivo;
        document.body.appendChild(enlace); enlace.click(); enlace.remove();
        setTimeout(() => URL.revokeObjectURL(url), 1000);
      }
    } catch (e) { setError(e.message); }
    finally { setCargando(false); }
  }

  function salir() {
    if (paso === 4 || window.confirm('¿Salir de Evaluar candidatos? Los cambios no finalizados se perderán.')) {
      setPreparacion(null); setConfirmacion(null);
      window.location.assign('/');
    }
  }

  return <main className="contenedor evaluar-candidatos">
    <header className="cabecera">
      <h1>Evaluar candidatos</h1>
    </header>

    <div ref={mensajeRef}>
      {error && <p role="alert" className="error mensaje-cu25">{error}</p>}
    </div>

    {paso === 1 && <>
      <section className="panel">
        <h2>Búsqueda de candidatos</h2>
        <form onSubmit={buscar}>
          <div className="campos">
            <label>Apellido <input maxLength={20} value={apellido} onChange={e => setApellido(e.target.value.toUpperCase())} placeholder="Apellido" /></label>
            <label>Nombre <input maxLength={20} value={nombre} onChange={e => setNombre(e.target.value.toUpperCase())} placeholder="Nombre" /></label>
            <label>Número de candidato <input inputMode="numeric" value={numero} onChange={e => setNumero(e.target.value)} placeholder="Nro. candidato" /></label>
          </div>
          <div className="acciones"><button type="submit" className="principal" disabled={cargando}>Buscar</button></div>
        </form>
        <TablaCandidatos candidatos={resultados} seleccionados={seleccionBusqueda} cambiar={cambiarBusqueda}
          titulo="Resultado de búsqueda" />
        <div className="acciones"><button type="button" onClick={agregar} disabled={cargando}>Agregar seleccionados</button></div>
      </section>
      <section className="panel">
        <TablaCandidatos candidatos={elegidos} seleccionados={seleccionQuitar} cambiar={cambiarQuitar}
          titulo="Candidatos a evaluar" />
        <div className="acciones"><button type="button" disabled={!elegidos.length} onClick={quitar}>Quitar seleccionados</button></div>
      </section>
      <div className="acciones"><button onClick={salir}>Salir</button><button className="principal" disabled={cargando} onClick={irAPuesto}>Siguiente</button></div>
    </>}

    {paso === 2 && <section className="panel">
      <h2>Evaluación de candidatos · Puesto</h2>
      <div className="campos">
        <label>Empresa
          <select value={empresa} onChange={e => { setEmpresa(e.target.value); setCodigoPuesto(''); setDetalle(null); }}>
            <option value="">Todas las empresas</option>
            {empresas.map(e => <option key={e} value={e}>{e}</option>)}
          </select>
        </label>
        <label>Función o puesto
          <select value={codigoPuesto} onChange={e => { setCodigoPuesto(e.target.value); setDetalle(null); }}>
            <option value="">Seleccionar puesto</option>
            {listaPuestos.map(p => <option key={p.codigo} value={p.codigo}>{p.nombre} (cód. {p.codigo})</option>)}
          </select>
        </label>
      </div>
      {detalle && <>
        <h3>Puesto: {detalle.nombre} · Empresa: {detalle.empresa}</h3>
        <div className="tabla-scroll"><table>
          <thead><tr><th>Competencia</th><th>Ponderación requerida</th><th>Empresa</th></tr></thead>
          <tbody>{detalle.competencias.map(c => <tr key={c.idCompetencia}>
            <td>{c.nombre}</td><td>{c.ponderacionRequerida}</td><td>{detalle.empresa}</td>
          </tr>)}</tbody>
        </table></div>
      </>}
      <div className="acciones">
        <button onClick={() => { setError(''); setPaso(1); }}>Volver</button>
        <button className="principal" disabled={cargando} onClick={preparar}>Siguiente</button>
        <button onClick={salir}>Salir</button>
      </div>
    </section>}

    {paso === 3 && preparacion && <section className="panel">
      <h2>Confirmación de la evaluación</h2>
      <div className="campos"><label>Nombre de la evaluación (obligatorio)<input type="text" required maxLength={150} value={nombreEvaluacion} disabled={cargando} onChange={e => setNombreEvaluacion(e.target.value)} /></label></div>
      <label className="descripcion-evaluacion">Descripción (opcional)<textarea rows={3} maxLength={2000} value={descripcionEvaluacion} disabled={cargando} onChange={e => setDescripcionEvaluacion(e.target.value)} /></label>
      <p>Función: <strong>{preparacion.puesto.nombre}</strong> · Empresa: <strong>{preparacion.puesto.empresa}</strong></p>
      <div className="tabla-scroll"><table>
        <thead><tr><th>Apellido</th><th>Nombre</th><th>Tipo documento</th><th>Nro. documento</th><th>Clave de ingreso</th></tr></thead>
        <tbody>{preparacion.candidatos.map(c => <tr key={c.nroCandidato}>
          <td>{c.apellido}</td><td>{c.nombre}</td><td>{c.tipoDocumento}</td><td>{c.documento}</td>
          <td><code className="clave-cu25">{c.claveIngreso}</code></td>
        </tr>)}</tbody>
      </table></div>
      <div className="acciones">
        <button onClick={() => { setPreparacion(null); setPaso(2); }}>Volver</button>
        <button className="principal" onClick={finalizar} disabled={cargando}>{cargando ? 'Guardando…' : 'Finalizar'}</button>
        <button onClick={salir}>Cancelar</button>
      </div>
    </section>}

    {paso === 4 && confirmacion && <section className="panel">
      <h2>Evaluación registrada</h2>
      <p><strong>Evaluación:</strong> {confirmacion.nombreEvaluacion} (ID {confirmacion.idEvaluacion})</p>
      {confirmacion.descripcion && <p><strong>Descripción:</strong> {confirmacion.descripcion}</p>}
      {confirmacion.fechaInicio && <p><strong>Fecha de inicio:</strong> {new Date(confirmacion.fechaInicio).toLocaleString('es-AR')}</p>}
      <p><strong>Cuestionarios activos:</strong> {confirmacion.candidatos.length}</p>
      <p><strong>Puntaje maximo por cuestionario:</strong> {confirmacion.puntajeMaximo?.toLocaleString('es-AR', { maximumFractionDigits: 2 })} puntos.</p>
      <div className="acciones">
        <button className="principal" disabled={cargando} onClick={exportar}>Exportar Excel (.xls)</button>
        <button onClick={salir}>Finalizar y salir</button>
      </div>
    </section>}
    <p className="atenuado" style={{ marginTop: 25 }}><button type="button" onClick={salir}>Volver al menu principal</button></p>
  </main>;
}
