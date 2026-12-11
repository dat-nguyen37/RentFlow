export interface CompressImageOptions {
  maxWidthOrHeight?: number;
  quality?: number;
  outputType?: 'image/jpeg' | 'image/webp';
}

/**
 * Compresses an image file client-side via HTML5 Canvas before uploading to MinIO via Presigned URL.
 */
export async function compressImageFile(
  file: File,
  options: CompressImageOptions = {},
): Promise<File> {
  const { maxWidthOrHeight = 1600, quality = 0.82, outputType = 'image/webp' } = options;

  if (!file.type.startsWith('image/')) {
    return file;
  }

  // Skip tiny images (< 120 KB) that are already JPEG/WebP/PNG
  if (file.size <= 120 * 1024 && ['image/jpeg', 'image/png', 'image/webp'].includes(file.type)) {
    return file;
  }

  const imageBitmap = await loadHtmlImage(file);
  const { width, height } = calculateTargetSize(
    imageBitmap.naturalWidth || imageBitmap.width,
    imageBitmap.naturalHeight || imageBitmap.height,
    maxWidthOrHeight,
  );

  const canvas = document.createElement('canvas');
  canvas.width = width;
  canvas.height = height;

  const ctx = canvas.getContext('2d');
  if (!ctx) {
    return file;
  }

  ctx.drawImage(imageBitmap, 0, 0, width, height);

  const targetMime = supportsCanvasMime(canvas, outputType) ? outputType : 'image/jpeg';
  const blob = await new Promise<Blob | null>((resolve) => {
    canvas.toBlob((result) => resolve(result), targetMime, quality);
  });

  if (!blob || blob.size >= file.size) {
    return file;
  }

  const ext = targetMime === 'image/webp' ? 'webp' : 'jpg';
  const baseName = file.name.replace(/\.[^.]+$/, '');
  return new File([blob], `${baseName}.${ext}`, {
    type: targetMime,
    lastModified: Date.now(),
  });
}

function calculateTargetSize(width: number, height: number, maxDim: number) {
  if (width <= maxDim && height <= maxDim) {
    return { width, height };
  }
  const ratio = width >= height ? maxDim / width : maxDim / height;
  return {
    width: Math.max(1, Math.round(width * ratio)),
    height: Math.max(1, Math.round(height * ratio)),
  };
}

function loadHtmlImage(file: File): Promise<HTMLImageElement> {
  return new Promise((resolve, reject) => {
    const objectUrl = URL.createObjectURL(file);
    const img = new Image();
    img.onload = () => {
      URL.revokeObjectURL(objectUrl);
      resolve(img);
    };
    img.onerror = (err) => {
      URL.revokeObjectURL(objectUrl);
      reject(err);
    };
    img.src = objectUrl;
  });
}

function supportsCanvasMime(canvas: HTMLCanvasElement, mime: string): boolean {
  try {
    return canvas.toDataURL(mime).startsWith(`data:${mime}`);
  } catch {
    return false;
  }
}
