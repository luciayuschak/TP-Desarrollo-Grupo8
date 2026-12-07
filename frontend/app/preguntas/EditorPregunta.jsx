'use client';

import { useEffect, useRef, useState } from 'react';
import { fetchConsultor } from '../autenticacion';

const API = process.env.NEXT_PUBLIC_API_URL || 'http://localhost:8080';

async function solicitar(ruta, opciones) {
  const respuesta = await fetchConsultor(`${API}${ruta}`, opciones);
  const datos = await respuesta.json().catch(() => ({}));
  if (!respuesta.ok) throw new Error(datos.error || `Error del servidor (${respuesta.status}).`);
  return datos;
}

export default function EditorPregunta({ id, volver }) {
  const [datos, setDatos] = useState(null);
  const [tipos, setTipos] = useState([]);
  const [alternativas, setAlternativas] = useState([]);
  const [pesos, setPesos] = useState({});
  const [error, setError] = useState('');
  const [ocupado, setOcupado] = useState(false);
  const [cargando, setCargando] = useState(true);
  const [exito, setExito] = useState(false);
  const nombreRef = useRef(null);
  const exitoRef = useRef(null);
  const original = useRef(null);

  useEffect(() => {
    let vigente = true;
    Promise.all([solicitar(`/api/preguntas/${id}`), solicitar('/api/preguntas/alta/tipos-respuesta')])
      .then(([pregunta, opciones]) => {
        if (!vigente) return;
        original.current = pregunta;
        setDatos({ ...pregunta, descripcion: pregunta.descripcion ?? '', idTipoRespuesta: String(pregunta.idTipoRespuesta) });
        setTipos(opciones);
        setAlternativas(pregunta.alternativas);
        setPesos(Object.fromEntries(pregunta.alternativas.map(a => [a.id, a.ponderacion ?? ''])));
      }).catch(e => { if (vigente) setError(e.message); })
      .finally(() => { if (vigente) setCargando(false); });
    return () => { vigente = false; };
  }, [id]);

  useEffect(() => { if (exito) exitoRef.current?.showModal(); }, [exito]);

  function cambiar(campo, valor) {
    setError('');
    setDatos(d => ({ ...d, [campo]: valor.toLocaleUpperCase('es-AR') }));
  }

  async function cambiarTipo(tipo) {
    setError('');
    setDatos(d => ({ ...d, idTipoRespuesta: tipo }));
    setAlternativas([]);
    setPesos({});
    if (!tipo) return;
    if (tipo === String(original.current.idTipoRespuesta)) {
      setAlternativas(original.current.alternativas);
      setPesos(Object.fromEntries(original.current.alternativas.map(a => [a.id, a.ponderacion ?? ''])));
      return;
    }
    setOcupado(true);
    try {
      setAlternativas(await solicitar(`/api/preguntas/alta/tipos-respuesta/${encodeURIComponent(tipo)}/items`));
    } catch (e) { setError(e.message); }
    finally { setOcupado(false); }
  }

  async function guardar(evento) {
    evento.preventDefault();
    if (ocupado || !datos) return;
    const errores = [];
    if (!datos.nombrePregunta.trim()) errores.push('Ingrese el nombre de pregunta.');
    if (!datos.pregunta.trim()) errores.push('Ingrese el texto de la pregunta.');
    if (!datos.idTipoRespuesta) errores.push('Seleccione una opción de respuesta.');
    if (datos.nombrePregunta.trim().length > 40) errores.push('El nombre de pregunta supera el máximo de 40 caracteres.');
    if (datos.pregunta.trim().length > 500) errores.push('El texto de la pregunta supera el máximo de 500 caracteres.');
    if (datos.descripcion.trim().length > 400) errores.push('La descripción supera el máximo de 400 caracteres.');
    if (datos.idTipoRespuesta && !alternativas.length) errores.push('La opción de respuesta seleccionada no tiene alternativas.');
    if (alternativas.some(a => pesos[a.id] === '' || pesos[a.id] == null)) errores.push('Asigne ponderación a todas las alternativas.');
    if (alternativas.some(a => pesos[a.id] !== '' && pesos[a.id] != null && (!Number.isFinite(Number(pesos[a.id])) || Number(pesos[a.id]) < 0 || Number(pesos[a.id]) > 10))) errores.push('Las ponderaciones deben estar entre 0 y 10.');
    if (errores.length) { setError(errores.join('\n')); return; }
    setError('');
    setOcupado(true);
    try {
      await solicitar(`/api/preguntas/${id}`, {
        method: 'PUT', headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ nombrePregunta: datos.nombrePregunta.trim(), pregunta: datos.pregunta.trim(),
          descripcion: datos.descripcion.trim() || null, idTipoRespuesta: Number(datos.idTipoRespuesta),
          ponderaciones: alternativas.map(a => ({ idItemRespuesta: a.id, ponderacion: Number(pesos[a.id]) })) })
      });
      setExito(true);
    } catch (e) {
      setError(e.message);
      if (/ya existe/i.test(e.message)) requestAnimationFrame(() => nombreRef.current?.focus());
    } finally { setOcupado(false); }
  }

  const suma = alternativas.reduce((total, a) => total + (Number(pesos[a.id]) || 0), 0);
  return <main className="contenedor alta-pregunta modificar-pregunta">
    <header className="cabecera"><h1>Modificar pregunta</h1></header>
    <section className="panel">
      {cargando ? <p>Cargando pregunta...</p> : !datos ? <>
        <p className="error" role="alert">{error}</p><button type="button" onClick={() => volver(false)}>Salir</button>
      </> : <form onSubmit={guardar} noValidate>
        <div className="campos-modificar-pregunta">
          <div className="referencias-pregunta">
            <p><strong>Competencia:</strong> {datos.competencia}</p>
            <p><strong>Factor:</strong> {datos.factor}</p>
          </div>
          <label>Nombre de pregunta
            <input ref={nombreRef} value={datos.nombrePregunta} disabled={ocupado || exito} onChange={e => cambiar('nombrePregunta', e.target.value)}/>
            <small className="contador-pregunta">{datos.nombrePregunta.length}/40</small>
          </label>
          <label>Opción de respuesta
            <select value={datos.idTipoRespuesta} disabled={ocupado || exito} onChange={e => cambiarTipo(e.target.value)}>
              <option value="">Seleccione opción de respuesta</option>
              {tipos.map(t => <option key={t.id} value={t.id}>{t.nombre}</option>)}
            </select>
          </label>
          <label>Pregunta
            <textarea rows={3} value={datos.pregunta} disabled={ocupado || exito} onChange={e => cambiar('pregunta', e.target.value)}/>
            <small className="contador-pregunta">{datos.pregunta.length}/500</small>
          </label>
          <label className="descripcion-modificar-pregunta">Descripción <span className="atenuado">Opcional</span>
            <textarea rows={3} value={datos.descripcion} disabled={ocupado || exito} onChange={e => cambiar('descripcion', e.target.value)}/>
            <small className="contador-pregunta">{datos.descripcion.length}/400</small>
          </label>
        </div>
        <h2>Alternativas y ponderaciones</h2>
        {alternativas.length > 0 && <>
          <div className="tabla-scroll"><table><thead><tr><th>Orden</th><th>Descripción</th><th>Ponderación</th></tr></thead>
            <tbody>{alternativas.map(a => <tr key={a.id}><td>{a.orden}</td><td>{a.descripcion}</td><td>
              <input className="peso-cu21" type="number" min="0" max="10" step="any" inputMode="decimal" aria-label={`Ponderación para ${a.descripcion}`} value={pesos[a.id] ?? ''} disabled={ocupado || exito} onChange={e => { setError(''); setPesos(p => ({ ...p, [a.id]: e.target.value })); }}/>
            </td></tr>)}</tbody></table></div>
          <p className="total-cu21">Suma actual: <strong>{Number(suma.toFixed(6))} / 10</strong></p>
        </>}
        {error && <p className="error error-pregunta" role="alert">{error}</p>}
        <div className="acciones pie-alta-catalogo">
          <button type="button" disabled={ocupado || exito} onClick={() => volver(false)}>Salir</button>
          <button type="submit" className="principal" disabled={ocupado || exito}>{ocupado ? 'Procesando...' : 'Aceptar'}</button>
        </div>
      </form>}
    </section>
    <dialog ref={exitoRef} className="dialogo-pregunta" onCancel={e => { e.preventDefault(); volver(true); }} aria-labelledby="exito-modificacion">
      <h2 id="exito-modificacion">La operación ha culminado con éxito</h2>
      <div className="acciones"><button type="button" className="principal" onClick={() => volver(true)}>Aceptar</button></div>
    </dialog>
  </main>;
}
