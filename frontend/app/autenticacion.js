export const API = process.env.NEXT_PUBLIC_API_URL || 'http://localhost:8080';

export async function consultarSesion() {
  const respuesta = await fetch(`${API}/api/autenticacion/sesion`, { credentials: 'include', cache: 'no-store' });
  if (respuesta.status === 401) return null;
  if (!respuesta.ok) throw new Error('No se pudo comprobar la sesión.');
  return respuesta.json();
}

export async function cerrarSesion() {
  const respuesta = await fetch(`${API}/api/autenticacion/salir`, { method: 'POST', credentials: 'include', cache: 'no-store' });
  if (!respuesta.ok) throw new Error('No se pudo cerrar la sesión.');
}

export async function ingresar(ruta, datos) {
  const respuesta = await fetch(`${API}${ruta}`, {
    method: 'POST', credentials: 'include', cache: 'no-store',
    headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(datos)
  });
  const cuerpo = await respuesta.json().catch(() => ({}));
  if (!respuesta.ok) throw new Error(cuerpo.error || 'No se pudo iniciar sesión.');
  return cuerpo;
}

export async function fetchConsultor(url, opciones = {}) {
  const respuesta = await fetch(url, { ...opciones, credentials: 'include', cache: 'no-store' });
  if (respuesta.status === 401 || respuesta.status === 403) window.location.replace('/');
  return respuesta;
}
