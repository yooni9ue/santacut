/** jsdom has no IntersectionObserver: this stand-in reports every observed element at the ratio set here (fully on screen by default). */
let ratio = 1;
const observers = new Set<FakeIntersectionObserver>();

class FakeIntersectionObserver implements IntersectionObserver {
  readonly root = null;
  readonly rootMargin = "0px";
  readonly scrollMargin = "0px";
  readonly thresholds: readonly number[] = [0];
  private readonly targets = new Set<Element>();

  constructor(private readonly callback: IntersectionObserverCallback) {}

  observe(target: Element) {
    this.targets.add(target);
    observers.add(this);
    this.report([target]);
  }

  unobserve(target: Element) { this.targets.delete(target); }

  disconnect() { this.targets.clear(); observers.delete(this); }

  takeRecords(): IntersectionObserverEntry[] { return []; }

  report(targets: Iterable<Element> = this.targets) {
    const entries = [...targets].map(target => ({ target, isIntersecting: ratio > 0, intersectionRatio: ratio }) as IntersectionObserverEntry);
    if (entries.length) this.callback(entries, this);
  }
}

/** Moves every observed element to [next] of it on screen and tells the observers. */
export function setOnScreenRatio(next: number) {
  ratio = next;
  observers.forEach(observer => observer.report());
}

export function installIntersectionObserver() {
  ratio = 1;
  observers.clear();
  globalThis.IntersectionObserver = FakeIntersectionObserver;
}
