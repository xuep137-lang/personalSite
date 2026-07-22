import gsap from "gsap";
import { ScrollTrigger } from "gsap/ScrollTrigger";

gsap.registerPlugin(ScrollTrigger);

export function useAnimations() {
  function fadeUp(el, opts = {}) {
    return gsap.from(el, { opacity: 0, y: 40, duration: 0.7, ease: "power3.out", ...opts });
  }

  function animateEnter(el) {
    gsap.from(el, { opacity: 0, y: 40, duration: 0.5, ease: "power2.out" });
  }

  function staggerCards(selector) {
    const els = typeof selector === "string" ? document.querySelectorAll(selector) : selector;
    if (!els.length) return;
    gsap.set(els, { opacity: 0, y: 30 });
    return gsap.to(els, {
      opacity: 1, y: 0, duration: 0.5, stagger: 0.06, ease: "power2.out",
      scrollTrigger: { trigger: els[0], start: "top 90%", toggleActions: "play none none none" }
    });
  }

  function fadeInNewCards(selector, prevCount) {
    if (prevCount <= 0) return staggerCards(selector);
    const els = document.querySelectorAll(selector);
    if (els.length <= prevCount) return;
    const fresh = Array.from(els).slice(prevCount);
    gsap.fromTo(fresh,
      { opacity: 0, y: 20 },
      { opacity: 1, y: 0, duration: 0.45, stagger: 0.06, ease: "power2.out" }
    );
  }

  function heroEntrance(selector) {
    const tl = gsap.timeline();
    tl.from(selector + " h1", { opacity: 0, y: 30, duration: 0.8, ease: "power3.out" })
      .from(selector + " p", { opacity: 0, y: 20, duration: 0.6, ease: "power3.out" }, "-=0.4");
    return tl;
  }

  function modalOpen(selector) {
    return gsap.from(selector, { opacity: 0, scale: 0.92, duration: 0.3, ease: "power2.out" });
  }

  function fadeIn(selector, opts = {}) {
    return gsap.from(selector, { opacity: 0, duration: 0.5, ...opts });
  }

  function slideIn(selector, fromX = 0) {
    return gsap.from(selector, { opacity: 0, x: fromX, duration: 0.5, ease: "power2.out" });
  }

  return { fadeUp, staggerCards, heroEntrance, modalOpen, fadeIn, slideIn, fadeInNewCards };
}
