'use client';

import { useEffect, useState } from 'react';
import { useRouter } from 'next/navigation';
import { consultarSesion } from './autenticacion';

export default function GuardiaConsultor({ children }) {
  const router = useRouter();
  const [autorizado, setAutorizado] = useState(false);
  const [error, setError] = useState('');
  useEffect(() => {
    let activo = true;
    consultarSesion().then(sesion => {
      if (!activo) return;
      if (sesion?.perfil === 'CONSULTOR') setAutorizado(true);
      else router.replace('/');
    }).catch(e => { if (activo) setError(e.message); });
    return () => { activo = false; };
  }, [router]);
  if (error) return <main className="contenedor"><p className="panel error" role="alert">{error}</p><button onClick={() => window.location.reload()}>Reintentar</button></main>;
  if (!autorizado) return <main className="contenedor"><p className="panel" role="status">Comprobando sesión…</p></main>;
  return children;
}
