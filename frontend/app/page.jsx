import Link from 'next/link';

const opciones = [
  { ruta: '/preguntas', titulo: 'Gestionar preguntas' },
  { ruta: '/orden-merito', titulo: 'Emitir orden de mérito' },
  { ruta: '/evaluar-candidatos', titulo: 'Evaluar candidatos' },
  { ruta: '/completar-cuestionario', titulo: 'Completar cuestionarios' }
];

export default function MenuPrincipal() {
  return <main className="contenedor menu-principal">
    <header className="cabecera">
      <h1>Menú principal</h1>
    </header>
    <nav className="opciones-menu" aria-label="Funciones disponibles">
      {opciones.map(opcion => <Link key={opcion.ruta} href={opcion.ruta} className="panel opcion-menu">
        <h2>{opcion.titulo}</h2>
        <span className="boton-enlace principal ingresar-menu">Ingresar</span>
      </Link>)}
    </nav>
  </main>;
}
