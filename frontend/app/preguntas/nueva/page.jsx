'use client';

import { fetchConsultor } from '../../autenticacion';

import { useEffect, useState } from 'react';
import { useRouter } from 'next/navigation';
import Link from 'next/link';

const URL_API = process.env.NEXT_PUBLIC_API_URL || 'http://localhost:8080';

async function solicitar(ruta, opciones) {
  const respuesta = await fetchConsultor(`${URL_API}${ruta}`, { cache: 'no-store', ...opciones });
  const datos = await respuesta.json().catch(() => ({}));
  if (!respuesta.ok) throw new Error(datos.error || `Error del servidor (${respuesta.status}).`);
  return datos;
}

const VACIO = { competencia: '', factor: '', nombre: '', texto: '', descripcion: '', tipo: '' };

export default function AltaPregunta() {
  const router = useRouter();
  const [formulario, setFormulario] = useState(VACIO);
  const [competencias, setCompetencias] = useState([]);
  const [factores, setFactores] = useState([]);
  const [tipos, setTipos] = useState([]);
  const [items, setItems] = useState([]);
  const [ponderaciones, setPonderaciones] = useState({});
  const [cargando, setCargando] = useState(false);
  const [cargandoOpciones, setCargandoOpciones] = useState(true);
  const [cargandoFactores, setCargandoFactores] = useState(false);
  const [cargandoItems, setCargandoItems] = useState(false);
  const [error, setError] = useState('');
  const [creada, setCreada] = useState(false);

  useEffect(() => {
    let vigente = true;
    Promise.all([
      solicitar('/api/preguntas/alta/competencias'),
      solicitar('/api/preguntas/alta/tipos-respuesta')
    ]).then(([competenciasNuevas, tiposNuevos]) => {
      if (vigente) {
        setCompetencias(competenciasNuevas);
        setTipos(tiposNuevos);
      }
    }).catch(e => { if (vigente) setError(e.message); })
      .finally(() => { if (vigente) setCargandoOpciones(false); });
    return () => { vigente = false; };
  }, []);

  useEffect(() => {
    let vigente = true;
    setFactores([]);
    if (!formulario.competencia) { setCargandoFactores(false); return () => { vigente = false; }; }
    setCargandoFactores(true);
    solicitar(`/api/preguntas/alta/factores?idCompetencia=${encodeURIComponent(formulario.competencia)}`)
      .then(resultado => { if (vigente) setFactores(resultado); })
      .catch(e => { if (vigente) setError(e.message); })
      .finally(() => { if (vigente) setCargandoFactores(false); });
    return () => { vigente = false; };
  }, [formulario.competencia]);

  useEffect(() => {
    let vigente = true;
    setItems([]);
    setPonderaciones({});
    if (!formulario.tipo) { setCargandoItems(false); return () => { vigente = false; }; }
    setCargandoItems(true);
    solicitar(`/api/preguntas/alta/tipos-respuesta/${encodeURIComponent(formulario.tipo)}/items`)
      .then(resultado => { if (vigente) setItems(resultado); })
      .catch(e => { if (vigente) setError(e.message); })
      .finally(() => { if (vigente) setCargandoItems(false); });
    return () => { vigente = false; };
  }, [formulario.tipo]);

  function cambiar(campo, valor) {
    setError('');
    if (campo === 'tipo') { setItems([]); setPonderaciones({}); }
    if (campo === 'competencia') { setFactores([]); }
    setFormulario(actual => ({
      ...actual,
      [campo]: valor,
      ...(campo === 'competencia' ? { factor: '' } : {})
    }));
  }

  function limpiarFormulario() {
    setFormulario({ ...VACIO });
    setPonderaciones({});
    setFactores([]);
    setItems([]);
    setCreada(false);
    setError('');
  }

  async function guardar(evento) {
    evento.preventDefault();
    setError('');
    const errores = [];
    if (!formulario.competencia) errores.push('Seleccione una competencia.');
    if (!formulario.factor) errores.push('Seleccione un factor.');
    if (!formulario.nombre.trim()) errores.push('Ingrese el nombre de pregunta.');
    if (!formulario.texto.trim()) errores.push('Ingrese el texto de la pregunta.');
    if (!formulario.tipo) errores.push('Seleccione una opción de respuesta.');
    if (formulario.nombre.trim().length > 40) errores.push('El nombre no puede superar 40 caracteres.');
    if (formulario.texto.trim().length > 500) errores.push('La pregunta no puede superar 500 caracteres.');
    if (formulario.descripcion.trim().length > 400) errores.push('La descripción no puede superar 400 caracteres.');
    if (items.length === 0) errores.push('El tipo de respuesta debe contener alternativas.');
    if (items.some(item => ponderaciones[item.id] === undefined || ponderaciones[item.id] === '')) {
      errores.push('Asigne ponderación a todas las alternativas.');
    }
    if (errores.length > 0) {
      setError(errores.join(' '));
      return;
    }
    const valores = items.map(item => Number(ponderaciones[item.id]));
    if (valores.some(v => !Number.isFinite(v) || v < 0 || v > 10)) {
      setError('Las ponderaciones deben ser números entre 0 y 10.');
      return;
    }
    const cuerpo = {
      idCompetencia: Number(formulario.competencia),
      idFactor: Number(formulario.factor),
      nombrePregunta: formulario.nombre.trim(),
      pregunta: formulario.texto.trim(),
      descripcion: formulario.descripcion.trim() || null,
      idTipoRespuesta: Number(formulario.tipo),
      ponderaciones: items.map(item => ({
        idItemRespuesta: item.id,
        ponderacion: Number(ponderaciones[item.id])
      }))
    };
    setCargando(true);
    try {
      await solicitar('/api/preguntas/alta', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(cuerpo)
      });
      setCreada(true);
    } catch (e) {
      setError(e.message || 'No se pudo guardar la pregunta.');
    } finally {
      setCargando(false);
    }
  }

  const suma = items.reduce((total, item) => total + (Number(ponderaciones[item.id]) || 0), 0);

  return (
    <main className="contenedor alta-pregunta">
      <header className="cabecera">
        <h1>Dar de alta pregunta</h1>
        <Link href="/preguntas" className="boton-enlace">Volver a Gestionar preguntas</Link>
      </header>

      {creada ? (
        <section className="panel" role="status" aria-live="polite">
          <h2>Pregunta registrada</h2>
          <div className="acciones">
            <button type="button" className="principal" onClick={limpiarFormulario}>Cargar otra</button>
            <button type="button" onClick={() => router.push('/preguntas')}>Volver a preguntas</button>
          </div>
        </section>
      ) : (
        <section className="panel" aria-labelledby="titulo-formulario">
          <h2 id="titulo-formulario">Datos de la nueva pregunta</h2>
          <form onSubmit={guardar} noValidate>
            <div className="campos">
              <label>Competencia <span className="atenuado">Obligatoria</span>
                <select value={formulario.competencia} disabled={cargandoOpciones || cargando} onChange={e => cambiar('competencia', e.target.value)}>
                  <option value="">Seleccione competencia</option>
                  {competencias.map(c => <option key={c.id} value={c.id}>{c.nombre}</option>)}
                </select>
              </label>
              <label>Factor <span className="atenuado">Obligatorio</span>
                <select value={formulario.factor} disabled={!formulario.competencia || cargandoFactores || cargando} onChange={e => cambiar('factor', e.target.value)}>
                  <option value="">Seleccione factor</option>
                  {factores.map(f => <option key={f.id} value={f.id}>{f.nombre}</option>)}
                </select>
              </label>
              <label>Opción de respuesta <span className="atenuado">Obligatoria</span>
                <select value={formulario.tipo} disabled={cargandoOpciones || cargando} onChange={e => cambiar('tipo', e.target.value)}>
                  <option value="">Seleccione opción de respuesta</option>
                  {tipos.map(t => <option key={t.id} value={t.id}>{t.nombre}</option>)}
                </select>
              </label>
            </div>
            <div className="campos-cu21">
              <label>Nombre de pregunta
                <input maxLength={40} value={formulario.nombre} disabled={cargando} onChange={e => cambiar('nombre', e.target.value.toLocaleUpperCase('es-AR'))} placeholder="Ej.: FUNDAMENTOS DE JAVA" />
              </label>
              <label>Pregunta
                <textarea rows={3} maxLength={500} value={formulario.texto} disabled={cargando} onChange={e => cambiar('texto', e.target.value.toLocaleUpperCase('es-AR'))} placeholder="Escriba el enunciado de la pregunta" />
              </label>
              <label>Descripción <span className="atenuado">Opcional</span>
                <textarea rows={2} maxLength={400} value={formulario.descripcion} disabled={cargando} onChange={e => cambiar('descripcion', e.target.value.toLocaleUpperCase('es-AR'))} placeholder="Aclaraciones adicionales" />
              </label>
            </div>

            <h2>Alternativas y ponderaciones</h2>
            {formulario.tipo && cargandoItems && <p className="atenuado">Cargando alternativas...</p>}
            {formulario.tipo && !cargandoItems && items.length === 0 && <p className="error">Esta opción de respuesta no tiene alternativas configuradas.</p>}
            {items.length > 0 && <>
              <div className="tabla-scroll">
                <table>
                  <thead><tr><th>Orden</th><th>Descripción</th><th>Ponderación</th></tr></thead>
                  <tbody>{items.map(item => <tr key={item.id}>
                    <td>{item.orden}</td>
                    <td>{item.descripcion}</td>
                    <td><input className="peso-cu21" aria-label={`Ponderación para ${item.descripcion}`} type="number" inputMode="decimal" min="0" max="10" step="any" disabled={cargando} value={ponderaciones[item.id] ?? ''} onChange={e => {
                      setError('');
                      setPonderaciones(actual => ({ ...actual, [item.id]: e.target.value }));
                    }} placeholder="0 a 10" /></td>
                  </tr>)}</tbody>
                </table>
              </div>
              <p className="total-cu21">Suma actual: <strong>{Number(suma.toFixed(6))} / 10</strong></p>
            </>}
            {error && <p className="error" role="alert">{error}</p>}
            <div className="acciones">
              <button className="principal" type="submit" disabled={cargando || cargandoOpciones || cargandoItems}>
                {cargando ? 'Guardando...' : 'Aceptar'}
              </button>
              <button type="button" disabled>Generar con IA</button>
              <button type="button" disabled={cargando} onClick={() => router.push('/preguntas')}>Cancelar</button>
            </div>
          </form>
        </section>
      )}
    </main>
  );
}
