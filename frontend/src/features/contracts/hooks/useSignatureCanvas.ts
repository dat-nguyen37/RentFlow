import { useCallback, useRef, useState } from 'react';
import type SignatureCanvas from 'react-signature-canvas';

export function useSignatureCanvas() {
  const canvasRef = useRef<SignatureCanvas | null>(null);
  const [hasStroke, setHasStroke] = useState(false);

  const handleEndStroke = useCallback(() => {
    const pad = canvasRef.current;
    if (pad) {
      setHasStroke(!pad.isEmpty());
    }
  }, []);

  const clear = useCallback(() => {
    canvasRef.current?.clear();
    setHasStroke(false);
  }, []);

  const exportPngBase64 = useCallback((): string | null => {
    const pad = canvasRef.current;
    if (!pad || pad.isEmpty()) {
      return null;
    }
    return pad.toDataURL('image/png');
  }, []);

  return {
    canvasRef,
    hasStroke,
    handleEndStroke,
    clear,
    exportPngBase64,
  };
}
