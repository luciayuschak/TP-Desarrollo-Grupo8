import './globals.css';

export const metadata = {
  title: 'Gestión de evaluaciones',
  description: 'Sistema de gestión de evaluaciones'
};

export default function Layout({ children }) {
  return (
    <html lang="es">
      <body>{children}</body>
    </html>
  );
}
