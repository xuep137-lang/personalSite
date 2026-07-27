const COOKIE_DOMAIN = window.location.hostname === 'localhost' ? '' : '.fuvanin.me'

export function setCookie(name: string, value: string, days = 7) {
  const expires = new Date(Date.now() + days * 86400000).toUTCString()
  const domain = COOKIE_DOMAIN ? `; domain=${COOKIE_DOMAIN}` : ''
  document.cookie = `${name}=${value}; expires=${expires}; path=/${domain}; SameSite=Lax`
}

export function getCookie(name: string): string | null {
  const match = document.cookie.match(new RegExp(`(?:^|; )${name}=([^;]*)`))
  return match ? decodeURIComponent(match[1]) : null
}

export function removeCookie(name: string) {
  const domain = COOKIE_DOMAIN ? `; domain=${COOKIE_DOMAIN}` : ''
  document.cookie = `${name}=; expires=Thu, 01 Jan 1970 00:00:00 UTC; path=/${domain}`
}
