import { useCallback, useEffect, useState } from 'react';
import Stage from './scene/Stage';
import { SLIDES } from './slides';
import { Logo } from './ui/Logo';

function readHash() {
  const n = parseInt(window.location.hash.replace('#', ''), 10);
  return Number.isFinite(n) && n >= 1 && n <= SLIDES.length ? n - 1 : 0;
}

export default function App() {
  const [index, setIndex] = useState(readHash);
  const go = useCallback((i: number) => setIndex(Math.max(0, Math.min(SLIDES.length - 1, i))), []);

  useEffect(() => {
    window.history.replaceState(null, '', `#${index + 1}`);
  }, [index]);

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      switch (e.key) {
        case 'ArrowRight':
        case 'ArrowDown':
        case 'PageDown':
        case ' ':
          e.preventDefault();
          go(index + 1);
          break;
        case 'ArrowLeft':
        case 'ArrowUp':
        case 'PageUp':
        case 'Backspace':
          e.preventDefault();
          go(index - 1);
          break;
        case 'Home':
          go(0);
          break;
        case 'End':
          go(SLIDES.length - 1);
          break;
        case 'f':
        case 'F':
          if (document.fullscreenElement) document.exitFullscreen();
          else document.documentElement.requestFullscreen().catch(() => {});
          break;
      }
    };
    const onHash = () => setIndex(readHash());
    window.addEventListener('keydown', onKey);
    window.addEventListener('hashchange', onHash);
    return () => {
      window.removeEventListener('keydown', onKey);
      window.removeEventListener('hashchange', onHash);
    };
  }, [index, go]);

  const slide = SLIDES[index];
  const Body = slide.Body;

  return (
    <div className="app">
      <Stage index={index} />
      <div className="vignette" />

      <section key={slide.id} className={`panel panel-${slide.panel ?? 'normal'}`}>
        {slide.kicker && <div className="kicker">{slide.kicker}</div>}
        {slide.title && <h2 className="title">{slide.title}</h2>}
        <div className="body">
          <Body />
        </div>
      </section>

      {!slide.hideCornerLogo && (
        <div className="corner-logo">
          <Logo size="sm" />
        </div>
      )}

      <footer className="footer">
        <span className="brand">
          <i className="dot" /> EcoPulse · OOP Project
        </span>
        <span className="counter">
          {String(index + 1).padStart(2, '0')} <small>/ {SLIDES.length}</small>
        </span>
      </footer>
      <div className="progress" style={{ width: `${((index + 1) / SLIDES.length) * 100}%` }} />
      <button className="nav nav-prev" onClick={() => go(index - 1)} disabled={index === 0} aria-label="Previous slide">
        ‹
      </button>
      <button className="nav nav-next" onClick={() => go(index + 1)} disabled={index === SLIDES.length - 1} aria-label="Next slide">
        ›
      </button>
    </div>
  );
}
