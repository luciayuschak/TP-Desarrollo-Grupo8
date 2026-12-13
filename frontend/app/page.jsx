'use client';

import { useEffect, useRef, useState } from 'react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { cerrarSesion, consultarSesion, ingresar } from './autenticacion';
import { prepararSonido, sonar } from './alerta';
import CampoSecreto from './CampoSecreto';

const opciones = [
  { ruta: '/importar-candidatos', titulo: 'Importar candidatos' },
  { ruta: '/gestion', titulo: 'Gestión' },
  { ruta: '/orden-merito', titulo: 'Emitir orden de mérito' },
  { ruta: '/evaluar-candidatos', titulo: 'Evaluar candidatos' }
];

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
    if (modo === 'CANDIDATO' && !tipo) {
      limpiarAlCerrar.current = false;
      setError('Seleccionar tipo documento'); sonar(sonido); return;
    }
    if (modo === 'CANDIDATO' && !(tipo === 'PP' ? /^[A-Z0-9]{1,30}$/i : /^[0-9]{1,30}$/).test(documento.trim())) {
      limpiarAlCerrar.current = false;
      setError(tipo === 'PP' ? 'El pasaporte debe contener únicamente letras y números.' : 'El número de documento debe contener únicamente números enteros, sin letras, puntos ni decimales.');
      sonar(sonido); return;
    }
    setProcesando(true);
    try {
      if (modo === 'CONSULTOR') {
        setSesion(await ingresar('/api/autenticacion/consultor', { usuario, contrasena }));
        limpiar(); setModo(null);
      } else {
        const datos = await ingresar('/api/cuestionario/autenticar', { tipoDocumento: tipo, documento: documento.trim(), clave });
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
      {!sesion && <p>Gestión de evaluaciones · Capital Humano</p>}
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
      <div className="opciones-acceso-cu01">
        <button type="button" className={modo === 'CONSULTOR' ? 'principal' : ''} aria-pressed={modo === 'CONSULTOR'} disabled={procesando} onClick={() => seleccionar('CONSULTOR')}>Ingresar como usuario consultor</button>
        <button type="button" className={modo === 'CANDIDATO' ? 'principal' : ''} aria-pressed={modo === 'CANDIDATO'} disabled={procesando} onClick={() => seleccionar('CANDIDATO')}>Realizar cuestionario</button>
      </div>
      {modo && <form className="formulario-cu01" onSubmit={autenticar} noValidate>
        <div className="campos">
          {modo === 'CONSULTOR' ? <>
            <label>Nombre de usuario<input ref={primerCampo} type="text" maxLength={15} autoComplete="username" value={usuario} disabled={procesando} onChange={e => setUsuario(e.target.value.toUpperCase().slice(0, 15))} required /></label>
            <CampoSecreto key="consultor" etiqueta="Contraseña" maxLength={20} autoComplete="current-password" value={contrasena} disabled={procesando} onChange={e => setContrasena(e.target.value)} />
          </> : <>
            <label>Tipo de documento<select ref={primerCampo} value={tipo} disabled={procesando} onChange={e => setTipo(e.target.value)} required>
              <option value="">Seleccionar</option>{['DNI', 'LE', 'LC', 'PP'].map(t => <option key={t} value={t}>{t}</option>)}
            </select></label>
            <label>Número de documento<input type="text" inputMode={tipo && tipo !== 'PP' ? 'numeric' : 'text'} maxLength={30} autoComplete="off" value={documento} disabled={procesando} onChange={e => setDocumento(e.target.value)} required /></label>
            <CampoSecreto key="candidato" etiqueta="Clave" maxLength={8} autoComplete="off" value={clave} disabled={procesando} onChange={e => setClave(e.target.value.toUpperCase())} />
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
