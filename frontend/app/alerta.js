export function prepararSonido() {
  try {
    const Audio = window.AudioContext || window.webkitAudioContext;
    if (!Audio) return null;
    const contexto = new Audio();
    contexto.resume().catch(() => {});
    return contexto;
  } catch { return null; }
}

export function sonar(contexto) {
  if (!contexto) return;
  try {
    const tono = contexto.createOscillator();
    const volumen = contexto.createGain();
    tono.frequency.value = 520;
    volumen.gain.value = 0.08;
    tono.connect(volumen).connect(contexto.destination);
    tono.onended = () => contexto.close().catch(() => {});
    tono.start();
    tono.stop(contexto.currentTime + 0.22);
  } catch { contexto.close().catch(() => {}); }
}
