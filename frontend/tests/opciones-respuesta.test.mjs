import assert from 'node:assert/strict';
import test from 'node:test';
import { validarAlta } from '../app/opciones-respuesta/validacion.mjs';

const datos = (opciones, nombre = 'Frecuencia', descripcion = 'D') => ({ nombre, descripcion, opciones });
const alternativa = (orden, descripcion) => ({ orden, descripcion });

test('acepta alternativas consecutivas', () => assert.deepEqual(validarAlta(datos([
  alternativa('1', 'Nunca'), alternativa('2', 'Siempre')
])), []));
test('el orden de carga no impide guardar', () => assert.deepEqual(validarAlta(datos([
  alternativa('2', 'Siempre'), alternativa('1', 'Nunca')
])), []));
test('informa todas las omisiones', () => {
  const errores = validarAlta(datos([alternativa('', ''), alternativa('2', ' ')], ' ', ' '));
  assert.equal(errores.filter(s => s.includes('Ingresar') || s.includes('ingresar')).length, 5);
});
test('rechaza lista vacía', () => assert.match(validarAlta(datos([])).join(), /dos alternativas/));
test('rechaza una sola alternativa', () => assert.match(validarAlta(datos([alternativa('1', 'Sí')])).join(), /dos alternativas/));
for (const orden of ['3', '1', '0', '-1', '1.5', '1e1', '999999999999999999999']) {
  test(`rechaza orden inválido ${orden}`, () => assert.match(validarAlta(datos([
    alternativa('1', 'Nunca'), alternativa(orden, 'Siempre')
  ])).join(), /consecutivo/));
}
test('rechaza descripciones duplicadas', () => assert.match(validarAlta(datos([
  alternativa('1', 'Sí'), alternativa('2', ' SÍ ')
])).join(), /más de una vez/));
test('valida las longitudes del esquema', () => {
  const errores = validarAlta(datos([alternativa('1', 'X'.repeat(201)), alternativa('2', 'B')], 'X'.repeat(121)));
  assert.match(errores.join(), /120 caracteres/);
  assert.match(errores.join(), /200 caracteres/);
});
