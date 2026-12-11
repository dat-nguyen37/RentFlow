import { useCallback, useState } from 'react';
import { compressImageFile, type CompressImageOptions } from '@/shared/utils/imageCompression';

export interface PresignedUploadTarget {
  uploadUrl: string;
  objectKey: string;
  publicUrl: string;
}

export interface UploadedFileResult {
  objectKey: string;
  publicUrl: string;
  fileName: string;
}

export interface UsePresignedUploadOptions {
  requestPresignedUrl: (params: { fileName: string; contentType: string }) => Promise<PresignedUploadTarget>;
  compress?: boolean;
  compressOptions?: CompressImageOptions;
}

export function usePresignedUpload({
  requestPresignedUrl,
  compress = true,
  compressOptions,
}: UsePresignedUploadOptions) {
  const [isUploading, setIsUploading] = useState(false);
  const [progress, setProgress] = useState(0);
  const [error, setError] = useState<string | null>(null);

  const uploadFiles = useCallback(
    async (files: File[]): Promise<UploadedFileResult[]> => {
      if (files.length === 0) {
        return [];
      }

      setIsUploading(true);
      setProgress(0);
      setError(null);

      const results: UploadedFileResult[] = [];
      try {
        for (let i = 0; i < files.length; i += 1) {
          const rawFile = files[i];
          const preparedFile =
            compress && rawFile.type.startsWith('image/')
              ? await compressImageFile(rawFile, compressOptions)
              : rawFile;

          const presigned = await requestPresignedUrl({
            fileName: preparedFile.name,
            contentType: preparedFile.type || 'image/jpeg',
          });

          const putResponse = await fetch(presigned.uploadUrl, {
            method: 'PUT',
            headers: {
              'Content-Type': preparedFile.type || 'image/jpeg',
            },
            body: preparedFile,
          });

          if (!putResponse.ok) {
            throw new Error(`Tải tệp "${preparedFile.name}" lên MinIO thất bại (HTTP ${putResponse.status})`);
          }

          results.push({
            objectKey: presigned.objectKey,
            publicUrl: presigned.publicUrl,
            fileName: preparedFile.name,
          });

          setProgress(Math.round(((i + 1) / files.length) * 100));
        }

        return results;
      } catch (err) {
        const message = err instanceof Error ? err.message : 'Tải ảnh lên thất bại';
        setError(message);
        throw err;
      } finally {
        setIsUploading(false);
      }
    },
    [compress, compressOptions, requestPresignedUrl],
  );

  const resetError = useCallback(() => setError(null), []);

  return {
    uploadFiles,
    isUploading,
    progress,
    error,
    resetError,
  };
}
