import Link from 'next/link';

const opciones = [
  { ruta: '/puestos', titulo: 'Gestionar puestos' },
  { ruta: '/competencias', titulo: 'Gestionar competencias' },
  { ruta: '/factores', titulo: 'Gestionar factores' },
  { ruta: '/preguntas', titulo: 'Gestionar preguntas' },
  { ruta: '/opciones-respuesta', titulo: 'Gestionar opciones de respuesta' }
];

export default function Gestion() {
  return <main className="contenedor">
    <header className="cabecera"><h1>Gestión</h1></header>
    <nav className="opciones-menu" aria-label="Opciones de gestión">
      {opciones.map(opcion => <Link key={opcion.ruta} href={opcion.ruta} className="panel opcion-menu">
        <h2>{opcion.titulo}</h2><span className="boton-enlace principal ingresar-menu">Ingresar</span>
      </Link>)}
    </nav>
    <div className="acciones pie-catalogo"><Link href="/" className="boton-enlace">Volver al menú principal</Link></div>
  </main>;
}
