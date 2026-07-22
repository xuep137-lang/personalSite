export function resolveImageUrl(img) {
  const raw = img?.imagePath || img?.imageUrl || "";
  if (raw.startsWith("/api/")) return raw;
  if (raw.startsWith("http")) return raw;
  return `/api/images/file/${raw}`;
}
