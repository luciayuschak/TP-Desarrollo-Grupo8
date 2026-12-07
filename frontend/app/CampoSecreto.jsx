'use client';

import { useEffect, useId, useState } from 'react';

export default function CampoSecreto({ etiqueta, value, ...props }) {
  const [visible, setVisible] = useState(false);
  const id = useId();
  useEffect(() => { if (!value) setVisible(false); }, [value]);
  return <div className="campo-secreto">
    <label htmlFor={id}>{etiqueta}</label>
    <div className="entrada-secreta">
      <input id={id} type={visible ? 'text' : 'password'} value={value} {...props} required />
      <button type="button" className="ver-secreto" aria-label={`${visible ? 'Ocultar' : 'Mostrar'} ${etiqueta.toLowerCase()}`}
        aria-pressed={visible} onClick={() => setVisible(v => !v)} disabled={props.disabled}>
        <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
          <path d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7-10-7-10-7Z" />
          <circle cx="12" cy="12" r="3" />
          {visible && <path d="M3 3l18 18" />}
        </svg>
      </button>
    </div>
  </div>;
}
