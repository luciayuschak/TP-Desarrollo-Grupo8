'use client';

import { useEffect, useState } from 'react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';

const API = process.env.NEXT_PUBLIC_API_URL || 'http://localhost:8080';

async function solicitar(ruta, metodo = 'GET', cuerpo = null) {
  const respuesta = await fetch(`${API}/api/cuestionario${ruta}`, {
    method: metodo,
    credentials: 'include',
    cache: 'no-store',
    headers: cuerpo === null ? {} : { 'Content-Type': 'application/json' },
    body: cuerpo === null ? undefined : JSON.stringify(cuerpo)
  });
  const datos = await respuesta.json().catch(() => ({}));
  if (!respuesta.ok) {
    const error = new Error(datos.error || `Error del servidor (${respuesta.status}).`);
    error.codigo = respuesta.status;
    throw error;
  }
  return datos;
}

function duracion(segundos) {
  if (segundos == null) return 'No disponible';
  const horas = Math.floor(segundos / 3600);
  const minutos = Math.floor(segundos % 3600 / 60);
  const resto = segundos % 60;
  return `${horas ? `${horas} h ` : ''}${minutos} min${resto ? ` ${resto} s` : ''}`;
}

function fechaLocal(valor) {
  if (!valor) return 'Sin ingresos anteriores';
  const fecha = new Date(valor);
  return Number.isNaN(fecha.getTime()) ? valor : fecha.toLocaleString('es-AR');
}

function respuestasDelBloque(bloque) {
  return Object.fromEntries((bloque?.preguntas || [])
    .filter(p => p.respuestaGuardada != null)
    .map(p => [p.idPreguntaCuestionario, String(p.respuestaGuardada)]));
}

export default function CompletarCuestionario() {
  const router = useRouter();
  const [cargando, setCargando] = useState(true);
  const [procesando, setProcesando] = useState(false);
  const [error, setError] = useState('');
  const [estado, setEstado] = useState(null);
  const [tipoDocumento, setTipoDocumento] = useState('DNI');
  const [documento, setDocumento] = useState('');
  const [clave, setClave] = useState('');
  const [respuestas, setRespuestas] = useState({});
  const [segundos, setSegundos] = useState(null);

  function actualizarEstado(datos) {
    setEstado(datos);
    setSegundos(datos.segundosRestantes);
    setRespuestas(respuestasDelBloque(datos.bloque));
    setError('');
  }

  useEffect(() => {
    let activo = true;
    solicitar('/actual')
      .then(datos => { if (activo) actualizarEstado(datos); })
      .catch(e => { if (activo && e.codigo !== 401) setError(e.message); })
      .finally(() => { if (activo) setCargando(false); });
    return () => { activo = false; };
  }, []);

  useEffect(() => {
    if (segundos == null || segundos <= 0 ||
        !['ACTIVO', 'EN_PROCESO'].includes(estado?.estado)) return;
    const reloj = setInterval(() => {
      setSegundos(actual => Math.max(0, (actual || 0) - 1));
    }, 1000);
    return () => clearInterval(reloj);
  }, [estado?.estado, segundos == null]);

  useEffect(() => {
    if (segundos !== 0 || !['ACTIVO', 'EN_PROCESO'].includes(estado?.estado)) return;
    let activo = true;
    solicitar('/actual').then(datos => { if (activo) actualizarEstado(datos); })
      .catch(e => { if (activo) setError(e.message); });
    return () => { activo = false; };
  }, [segundos, estado?.estado]);

  async function ingresar(evento) {
    evento.preventDefault();
    setProcesando(true);
    setError('');
    try {
      actualizarEstado(await solicitar('/autenticar', 'POST', { tipoDocumento, documento, clave }));
      setClave('');
    } catch (e) { setError(e.message); }
    finally { setProcesando(false); }
  }

  async function iniciar() {
    setProcesando(true);
    setError('');
    try { actualizarEstado(await solicitar('/iniciar', 'POST')); }
    catch (e) { setError(e.message); }
    finally { setProcesando(false); }
  }

  async function siguiente(evento) {
    evento.preventDefault();
    const bloque = estado?.bloque;
    if (!bloque) return;
    const pendientes = bloque.preguntas.filter(p => !respuestas[p.idPreguntaCuestionario]);
    if (pendientes.length) {
      setError(`Respondé todas las preguntas. Faltan: ${pendientes.map(p => p.nombre || p.texto).join(', ')}.`);
      return;
    }
    setProcesando(true);
    setError('');
    try {
      actualizarEstado(await solicitar('/responder', 'POST', {
        numeroBloque: bloque.numero,
        respuestas: bloque.preguntas.map(p => ({
          idPreguntaCuestionario: p.idPreguntaCuestionario,
          idItem: Number(respuestas[p.idPreguntaCuestionario])
        }))
      }));
    } catch (e) { setError(e.message); }
    finally { setProcesando(false); }
  }

  async function salir() {
    if (estado?.estado === 'EN_PROCESO' &&
        !window.confirm('Se guardarán las respuestas seleccionadas de este bloque y los bloques ya finalizados. ¿Querés salir?')) return;
    setProcesando(true);
    setError('');
    try {
      if (estado?.estado === 'EN_PROCESO' && estado?.bloque) {
        const bloque = estado.bloque;
        const actuales = bloque.preguntas.filter(p => respuestas[p.idPreguntaCuestionario]);
        await solicitar('/borrador', 'POST', {
          numeroBloque: bloque.numero,
          respuestas: actuales.map(p => ({
            idPreguntaCuestionario: p.idPreguntaCuestionario,
            idItem: Number(respuestas[p.idPreguntaCuestionario])
          }))
        });
      }
      await solicitar('/salir', 'POST');
      setEstado(null);
      setRespuestas({});
      router.push('/');
    } catch (e) { setError(`No se pudo guardar y salir: ${e.message}`); }
    finally { setProcesando(false); }
  }

  const bloque = estado?.bloque;
  const esUltimo = bloque && bloque.numero === bloque.total;

  return (
    <main className="contenedor completar-cuestionario">
      <header className="cabecera">
        <h1>Completar cuestionario</h1>
      </header>

      {cargando && <section className="panel" role="status">Comprobando si tenés una sesión abierta…</section>}

      {!cargando && !estado && (
        <section className="panel">
          <h2>Ingreso del candidato</h2>
          <form onSubmit={ingresar}>
            <div className="campos">
              <label>Tipo de documento
                <select value={tipoDocumento} onChange={e => setTipoDocumento(e.target.value)}>
                  {['DNI', 'LE', 'LC', 'PP'].map(t => <option key={t} value={t}>{t}</option>)}
                </select>
              </label>
              <label>Número de documento
                <input type="text" inputMode="numeric" autoComplete="off" maxLength={30}
                  required value={documento} onChange={e => setDocumento(e.target.value.toUpperCase())} />
              </label>
              <label>Clave de ingreso
                <input type="password" maxLength={8} minLength={8} required
                  autoComplete="off" value={clave} onChange={e => setClave(e.target.value.toUpperCase())} />
              </label>
            </div>
            <div className="acciones">
              <button type="submit" className="principal" disabled={procesando}>
                {procesando ? 'Ingresando…' : 'Ingresar'}
              </button>
              <Link href="/" className="boton-enlace">Cancelar</Link>
            </div>
          </form>
        </section>
      )}

      {!cargando && estado && (
        <>
          <section className="panel resumen-cu26">
            <h2>Datos del cuestionario</h2>
            <dl className="datos-cu26">
              <div className="columna-cu26">
                <div><dt>Nombre y apellido</dt><dd>{estado.nombre} {estado.apellido}</dd></div>
                <div><dt>Documento</dt><dd>{estado.tipoDocumento} {estado.documento}</dd></div>
                <div><dt>Estado</dt><dd>{estado.estado.replaceAll('_', ' ')}</dd></div>
              </div>
              <div className="columna-cu26">
                <div><dt>Empresa</dt><dd>{estado.empresa}</dd></div>
                <div><dt>Puesto a evaluar</dt><dd>{estado.puesto}</dd></div>
                {estado.estado === 'ACTIVO' && (
                  <div><dt>Último ingreso registrado</dt><dd>{fechaLocal(estado.fechaUltimoIngreso)}</dd></div>
                )}
              </div>
              <div className="columna-cu26">
                {estado.estado === 'ACTIVO' && (
                  <div><dt>Tiempo máximo para responder</dt><dd>{duracion(estado.tiempoMaximoSegundos)}</dd></div>
                )}
                {segundos != null && ['ACTIVO', 'EN_PROCESO'].includes(estado.estado) && (
                  <div><dt>{estado.estado === 'ACTIVO' ? 'Tiempo restante para iniciar' : 'Tiempo restante para responder'}</dt><dd>{duracion(segundos)}</dd></div>
                )}
                <div><dt>Accesos</dt><dd>{estado.cantidadAccesos} de {estado.maximoAccesos}</dd></div>
              </div>
            </dl>
          </section>

          {estado.estado === 'ACTIVO' && (
            <section className="panel">
              <h2>Instrucciones</h2>
              <p>{estado.instrucciones}</p>
              <div className="acciones">
                <button className="principal" disabled={procesando} onClick={iniciar}>Aceptar y comenzar</button>
                <button type="button" disabled={procesando} onClick={salir}>Cancelar</button>
              </div>
            </section>
          )}

          {estado.estado === 'EN_PROCESO' && bloque && (
            <section className="panel">
              <div className="cabecera-bloque-cu26">
                <h2>Bloque {bloque.numero} de {bloque.total}</h2>
                <span>{Math.round((bloque.numero - 1) / bloque.total * 100)}% de bloques completados</span>
              </div>
              <form onSubmit={siguiente}>
                {bloque.preguntas.map((pregunta, indice) => (
                  <fieldset key={pregunta.idPreguntaCuestionario} className="pregunta-cu26">
                    <legend>{indice + 1}. {pregunta.nombre ? `${pregunta.nombre}: ` : ''}{pregunta.texto}</legend>
                    {pregunta.opciones.map(opcion => (
                      <label key={opcion.idItem} className="opcion-cu26">
                        <input type="radio" name={`pregunta-${pregunta.idPreguntaCuestionario}`}
                          value={opcion.idItem} checked={respuestas[pregunta.idPreguntaCuestionario] === String(opcion.idItem)}
                          onChange={() => { setRespuestas(prev => ({ ...prev, [pregunta.idPreguntaCuestionario]: String(opcion.idItem) })); setError(''); }} />
                        <span>{opcion.descripcion}</span>
                      </label>
                    ))}
                  </fieldset>
                ))}
                <div className="acciones">
                  <button type="submit" className="principal" disabled={procesando}>
                    {procesando ? 'Guardando…' : esUltimo ? 'Finalizar cuestionario' : 'Siguiente'}
                  </button>
                  <button type="button" disabled={procesando} onClick={salir}>Guardar y salir</button>
                </div>
              </form>
            </section>
          )}

          {['COMPLETO', 'INCOMPLETO', 'SIN_CONTESTAR'].includes(estado.estado) && (
            <section className="panel" role="status">
              <h2>{estado.estado === 'COMPLETO' ? 'Cuestionario completado' : 'Cuestionario no disponible'}</h2>
              {estado.estado !== 'COMPLETO' && estado.mensaje && (
                <p className="error" role="alert">{estado.mensaje}</p>
              )}
              <div className="acciones">
                <button type="button" disabled={procesando} onClick={salir}>Salir</button>
              </div>
            </section>
          )}
        </>
      )}
      {error && <p className="error panel" role="alert">{error}</p>}
    </main>
  );
}
