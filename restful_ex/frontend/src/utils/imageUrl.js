export function resolveImageUrl(img) {
  const raw = img?.imagePath || img?.imageUrl || "";
  if (raw.startsWith("/api/")) return "/projects/image-share" + raw;
  if (raw.startsWith("http")) return raw;
  return `/projects/image-share/api/images/file/${raw}`;
}
