export function validarAlta(datos) {
  const errores = [];
  const nombre = datos.nombre.trim().toUpperCase();
  if (!nombre) errores.push('Ingresar nombre de la opción de respuesta.');
  else if (nombre.length > 120) errores.push('El nombre admite hasta 120 caracteres.');
  if (!datos.descripcion.trim()) errores.push('Ingresar descripción de la opción de respuesta.');
  if (datos.opciones.length < 2) errores.push('Ingresar al menos dos alternativas.');
  const ordenes = new Set();
  const descripciones = new Set();
  let ordenIncorrecto = false;
  let repetida = false;
  datos.opciones.forEach((a, i) => {
    const orden = Number(a.orden);
    if (!String(a.orden).trim()) errores.push(`Fila ${i + 1}: ingresar orden de visualización.`);
    if (!/^\d+$/.test(String(a.orden)) || !Number.isSafeInteger(orden) || orden < 1 || orden > datos.opciones.length || ordenes.has(orden)) ordenIncorrecto = true;
    ordenes.add(orden);
    const descripcion = a.descripcion.trim().toUpperCase();
    if (!descripcion) errores.push(`Fila ${i + 1}: ingresar descripción de la alternativa.`);
    else {
      if (descripcion.length > 200) errores.push(`Fila ${i + 1}: la descripción admite hasta 200 caracteres.`);
      if (descripciones.has(descripcion)) repetida = true;
      descripciones.add(descripcion);
    }
  });
  if (ordenIncorrecto) errores.push('El orden de visualización debe ser consecutivo, desde 1, sin repetirse.');
  if (repetida) errores.push('La descripción de una alternativa está más de una vez en la opción de respuesta.');
  return errores;
}
