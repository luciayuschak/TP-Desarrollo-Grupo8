'use client';

import { useEffect, useRef, useState } from 'react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { cerrarSesion, consultarSesion, ingresar } from './autenticacion';

const opciones = [
  { ruta: '/importar-candidatos', titulo: 'Importar candidatos' },
  { ruta: '/preguntas', titulo: 'Gestionar preguntas' },
  { ruta: '/orden-merito', titulo: 'Emitir orden de mérito' },
  { ruta: '/evaluar-candidatos', titulo: 'Evaluar candidatos' }
];

function prepararSonido() {
  try {
    const Audio = window.AudioContext || window.webkitAudioContext;
    if (!Audio) return null;
    const contexto = new Audio();
    contexto.resume().catch(() => {});
    return contexto;
  } catch { return null; }
}

function sonar(contexto) {
  if (!contexto) return;
  try {
    const tono = contexto.createOscillator();
    const volumen = contexto.createGain();
    tono.frequency.value = 520;
    volumen.gain.value = 0.08;
    tono.connect(volumen).connect(contexto.destination);
    tono.onended = () => contexto.close().catch(() => {});
    tono.start();
    tono.stop(contexto.currentTime + 0.22);
  } catch { contexto.close().catch(() => {}); }
}

export default function Inicio() {
  const router = useRouter();
  const [sesion, setSesion] = useState(null);
  const [cargando, setCargando] = useState(true);
  const [modo, setModo] = useState(null);
  const [salida, setSalida] = useState(false);
  const [usuario, setUsuario] = useState('');
  const [contrasena, setContrasena] = useState('');
  const [tipo, setTipo] = useState('');
  const [documento, setDocumento] = useState('');
  const [clave, setClave] = useState('');
  const [procesando, setProcesando] = useState(false);
  const [error, setError] = useState('');
  const dialogo = useRef(null);
  const primerCampo = useRef(null);
  const limpiarAlCerrar = useRef(false);

  useEffect(() => {
    let activo = true;
    consultarSesion().then(datos => {
      if (!activo) return;
      if (datos?.perfil === 'CANDIDATO') router.replace('/completar-cuestionario');
      else setSesion(datos);
    }).catch(e => { if (activo) setError(e.message); })
      .finally(() => { if (activo) setCargando(false); });
    return () => { activo = false; };
  }, [router]);

  useEffect(() => {
    if (error && dialogo.current && !dialogo.current.open) dialogo.current.showModal();
  }, [error, cargando]);

  function limpiar() {
    setUsuario(''); setContrasena(''); setTipo(''); setDocumento(''); setClave('');
  }

  function seleccionar(nuevoModo) {
    limpiar(); setModo(nuevoModo);
  }

  function cerrarError() {
    setError('');
    if (limpiarAlCerrar.current) limpiar();
    limpiarAlCerrar.current = false;
    requestAnimationFrame(() => primerCampo.current?.focus());
  }

  async function autenticar(evento) {
    evento.preventDefault();
    if (procesando) return;
    const sonido = prepararSonido();
    setProcesando(true);
    try {
      if (modo === 'CONSULTOR') {
        setSesion(await ingresar('/api/autenticacion/consultor', { usuario, contrasena }));
        limpiar(); setModo(null);
      } else {
        const datos = await ingresar('/api/cuestionario/autenticar', { tipoDocumento: tipo, documento, clave });
        if (['ACTIVO', 'EN_PROCESO'].includes(datos.estado)) {
          limpiar(); router.replace('/completar-cuestionario');
        } else throw new Error(datos.mensaje || 'Los datos ingresados no son válidos o no existe un cuestionario para el Candidato');
      }
      sonido?.close().catch(() => {});
    } catch (e) {
      limpiarAlCerrar.current = true;
      setError(e.message); sonar(sonido);
    } finally { setProcesando(false); }
  }

  async function salir() {
    if (procesando) return;
    setProcesando(true);
    try {
      await cerrarSesion(); setSesion(null); seleccionar(null); setSalida(true);
    } catch (e) { setError(e.message); }
    finally { setProcesando(false); }
  }

  return <main className={`contenedor ${sesion?.perfil === 'CONSULTOR' ? 'menu-principal' : 'autenticacion-cu01'}`}>
    <header className="cabecera">
      <h1>{sesion?.perfil === 'CONSULTOR' ? 'Menú principal' : 'Autenticar usuario'}</h1>
      {!sesion && <p>Gestión de evaluaciones · Capit@l Humano</p>}
    </header>
    {cargando ? <section className="panel" role="status">Comprobando sesión…</section> : sesion?.perfil === 'CONSULTOR' ? <>
      <section className="panel sesion-cu01"><span>Consultor: <strong>{sesion.usuario}</strong></span><button disabled={procesando} onClick={salir}>Cerrar sesión</button></section>
      <nav className="opciones-menu" aria-label="Funciones disponibles">
        {opciones.map(opcion => <Link key={opcion.ruta} href={opcion.ruta} className="panel opcion-menu">
          <h2>{opcion.titulo}</h2><span className="boton-enlace principal ingresar-menu">Ingresar</span>
        </Link>)}
      </nav>
    </> : salida ? <section className="panel">
      <h2>Ingreso finalizado</h2>
      <button className="principal" onClick={() => setSalida(false)}>Volver a ingresar</button>
    </section> : <section className="panel">
      <h2>Tipo de acceso</h2>
      <div className="opciones-acceso-cu01">
        <button type="button" className={modo === 'CONSULTOR' ? 'principal' : ''} aria-pressed={modo === 'CONSULTOR'} disabled={procesando} onClick={() => seleccionar('CONSULTOR')}>Ingresar como usuario consultor</button>
        <button type="button" className={modo === 'CANDIDATO' ? 'principal' : ''} aria-pressed={modo === 'CANDIDATO'} disabled={procesando} onClick={() => seleccionar('CANDIDATO')}>Realizar cuestionario</button>
      </div>
      {modo && <form className="formulario-cu01" onSubmit={autenticar} noValidate>
        <div className="campos">
          {modo === 'CONSULTOR' ? <>
            <label>Nombre de usuario<input ref={primerCampo} type="text" maxLength={15} autoComplete="username" value={usuario} disabled={procesando} onChange={e => setUsuario(e.target.value.toUpperCase().slice(0, 15))} required /></label>
            <label>Contraseña<input type="password" maxLength={20} autoComplete="current-password" value={contrasena} disabled={procesando} onChange={e => setContrasena(e.target.value)} required /></label>
          </> : <>
            <label>Tipo de documento<select ref={primerCampo} value={tipo} disabled={procesando} onChange={e => setTipo(e.target.value)} required>
              <option value="">Seleccionar</option>{['DNI', 'LE', 'LC', 'PP'].map(t => <option key={t} value={t}>{t}</option>)}
            </select></label>
            <label>Número de documento<input type="text" maxLength={30} autoComplete="off" value={documento} disabled={procesando} onChange={e => setDocumento(e.target.value.toUpperCase())} required /></label>
            <label>Clave<input type="password" maxLength={8} autoComplete="off" value={clave} disabled={procesando} onChange={e => setClave(e.target.value.toUpperCase())} required /></label>
          </>}
        </div>
        <div className="acciones">
          <button className="principal" type="submit" disabled={procesando}>{procesando ? 'Ingresando…' : 'Ingresar'}</button>
          <button type="button" onClick={salir} disabled={procesando}>Salir</button>
        </div>
      </form>}
      {!modo && <div className="acciones"><button type="button" disabled={procesando} onClick={salir}>Salir</button></div>}
    </section>}
    <dialog ref={dialogo} className="error-cu01" onClose={cerrarError} aria-labelledby="titulo-error-cu01" aria-describedby="mensaje-error-cu01">
      <h2 id="titulo-error-cu01">Error</h2>
      <p id="mensaje-error-cu01" className="error" role="alert">{error}</p>
      <form method="dialog"><button autoFocus className="principal">Aceptar</button></form>
    </dialog>
  </main>;
}
