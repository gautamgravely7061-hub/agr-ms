import { useEffect, useState } from "react";
import { monitoringApi } from "../api/monitoringApi";

interface AuthorizedImageProps {
  imageId: number;
  alt: string;
}

export function AuthorizedImage({ imageId, alt }: AuthorizedImageProps) {
  const [objectUrl, setObjectUrl] = useState<string | null>(null);
  const [failed, setFailed] = useState(false);

  useEffect(() => {
    let active = true;
    let localUrl: string | null = null;

    monitoringApi
      .fetchAuthorizedImageBlob(imageId)
      .then((blob) => {
        if (!active) return;
        localUrl = URL.createObjectURL(blob);
        setObjectUrl(localUrl);
      })
      .catch(() => {
        if (active) setFailed(true);
      });

    return () => {
      active = false;
      if (localUrl) {
        URL.revokeObjectURL(localUrl);
      }
    };
  }, [imageId]);

  if (failed) {
    return <span className="muted">Preview unavailable</span>;
  }

  if (!objectUrl) {
    return <span className="muted">Loading image...</span>;
  }

  return (
    <img
      src={objectUrl}
      alt={alt}
      className="authorized-thumb"
    />
  );
}
