'use client';

import { useRef, useState } from 'react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { API, fetchConsultor } from '../autenticacion';

const MAX_BYTES = 5 * 1024 * 1024;

export default function ImportarCandidatos() {
  const router = useRouter();
  const [archivo, setArchivo] = useState(null);
  const [procesando, setProcesando] = useState(false);
  const [resultado, setResultado] = useState(null);
  const [error, setError] = useState('');
  const enCurso = useRef(false);
  const operacion = useRef(null);
  const cancelarSolicitado = useRef(false);
  const cancelacion = useRef(null);
  const [cancelando, setCancelando] = useState(false);

  async function solicitarCancelacion() {
    if (!operacion.current) return;
    if (!cancelacion.current) {
      cancelacion.current = (async () => {
        const respuesta = await fetchConsultor(`${API}/api/candidatos/importar/cancelar?operacion=${encodeURIComponent(operacion.current)}`, { method: 'POST' });
        const cuerpo = await respuesta.json().catch(() => ({}));
        if (!respuesta.ok) throw new Error(cuerpo.error || 'No se pudo cancelar la importación.');
        return cuerpo.cancelada;
      })();
    }
    return cancelacion.current;
  }

  async function cancelar() {
    if (!enCurso.current) { router.push('/'); return; }
    cancelarSolicitado.current = true;
    setCancelando(true);
    if (!operacion.current) return;
    try {
      const cancelada = await solicitarCancelacion();
      if (cancelada) router.replace('/');
      else setError('La importación ya está finalizando. Esperá el resultado.');
    } catch (e) { setError(e.message); }
    finally { setCancelando(false); }
  }

  async function importar(evento) {
    evento.preventDefault();
    if (enCurso.current) return;
    setError('');
    if (!archivo || !archivo.name.toLowerCase().endsWith('.csv') || archivo.size === 0) {
      setError('Seleccioná un archivo CSV válido.'); return;
    }
    if (archivo.size > MAX_BYTES) { setError('El archivo supera los 5 MB.'); return; }
    enCurso.current = true;
    operacion.current = null;
    cancelarSolicitado.current = false;
    cancelacion.current = null;
    setProcesando(true);
    try {
      const preparada = await fetchConsultor(`${API}/api/candidatos/importar/preparar`, { method: 'POST' });
      const preparacion = await preparada.json().catch(() => ({}));
      if (!preparada.ok || !preparacion.operacion) throw new Error(preparacion.error || 'No se pudo preparar la importación.');
      operacion.current = preparacion.operacion;
      if (cancelarSolicitado.current) {
        if (await solicitarCancelacion()) { router.replace('/'); return; }
      }
      const datos = new FormData();
      datos.append('operacion', operacion.current);
      datos.append('archivo', archivo);
      const respuesta = await fetchConsultor(`${API}/api/candidatos/importar`, { method: 'POST', body: datos });
      const cuerpo = await respuesta.json().catch(() => ({}));
      if (!respuesta.ok) throw new Error(respuesta.status === 413 ? 'El archivo supera los 5 MB.' : cuerpo.error || 'No se pudo completar la importación.');
      setResultado(cuerpo);
    } catch (e) {
      if (cancelarSolicitado.current && cancelacion.current && await cancelacion.current.catch(() => false)) {
        router.replace('/'); return;
      }
      setError(e.message || 'No se pudo completar la importación.');
    } finally {
      enCurso.current = false; setProcesando(false); setCancelando(false);
    }
  }

  return <main className="contenedor importar-candidatos">
    <header className="cabecera"><h1>Importar candidatos</h1></header>
    {resultado ? <section className="panel" aria-live="polite">
      <h2>Importación realizada con éxito</h2>
      <dl className="estadisticas-cu06">
        <div><dt>Candidatos creados</dt><dd>{resultado.creados}</dd></div>
        <div><dt>Candidatos actualizados</dt><dd>{resultado.actualizados}</dd></div>
        <div><dt>Candidatos eliminados</dt><dd>{resultado.eliminados}</dd></div>
      </dl>
      <div className="acciones"><Link href="/" className="boton-enlace principal">Aceptar</Link></div>
    </section> : <section className="panel">
      <form onSubmit={importar} noValidate>
        <label htmlFor="archivo-cu06">Archivo CSV de candidatos</label>
        <input id="archivo-cu06" type="file" accept=".csv,text/csv" disabled={procesando}
          onChange={e => { setArchivo(e.target.files?.[0] || null); setError(''); }} />
        <p>CSV UTF-8, separado por punto y coma (;), con encabezados en la primera fila. Máximo 5 MB.</p>
        <details>
          <summary>Consultar formato del archivo</summary>
          <p>Encabezados en el orden requerido:</p>
          <p style={{ overflowWrap: 'anywhere' }}>Nro candidato;Apellido;Nombre;Nro documento;Tipo documento;Fecha de nacimiento;Género;Nacionalidad;Email;Escolaridad;Eliminado</p>
          <p>DNI, LE y LC: solo dígitos. PP: letras y números. Fecha: aaaa-mm-dd. Género: H/M. Eliminado: True/False.</p>
        </details>
        {error && <p className="error" role="alert" style={{ overflowWrap: 'anywhere' }}>{error}</p>}
        {procesando && <div role="status" className="progreso-cu06"><progress aria-label="Importando candidatos" /><span>Importando candidatos…</span></div>}
        <div className="acciones">
          <button className="principal" type="submit" disabled={procesando || !archivo}>Importar</button>
          <button type="button" onClick={cancelar} disabled={cancelando}>{cancelando ? 'Cancelando…' : 'Cancelar'}</button>
        </div>
      </form>
    </section>}
  </main>;
}
