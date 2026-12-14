import { describe, expect, it } from 'vitest'
import { validarDescripcion } from './similares'

// P11 · Entrada no válida antes de llamar al backend
describe('validarDescripcion', () => {
  it('pide la descripción si está vacía', () => {
    expect(validarDescripcion('   ')).toBe('Describe tu problema')
  })

  it('rechaza descripciones de menos de 20 caracteres', () => {
    expect(validarDescripcion('No enciende')).toMatch(/entre 20 y 2000/)
  })

  it('rechaza descripciones de más de 2000 caracteres', () => {
    expect(validarDescripcion('a'.repeat(2001))).toMatch(/entre 20 y 2000/)
  })

  it('acepta una descripción normal sin contar los espacios de los extremos', () => {
    expect(validarDescripcion('   Mi portátil no enciende a los 10 meses   ')).toBe('')
  })
})
