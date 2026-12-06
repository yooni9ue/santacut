(function () {
  var deck = document.querySelector('[data-deck]');
  if (!deck) return;
  var stage = deck.querySelector('[data-stage]');
  var cards = deck.querySelectorAll('[data-card]');
  var nav = deck.querySelector('[data-nav]');
  var position = deck.querySelector('[data-position]');
  var prev = deck.querySelector('[data-prev]');
  var next = deck.querySelector('[data-next]');
  if (!stage || !cards.length || !nav || !position || !prev || !next) return;
  if ('scrollRestoration' in history) history.scrollRestoration = 'manual';
  var current = 0;
  var moving = false;
  var neighbor = -1;
  var timer = null;
  var reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)');
  var links = deck.querySelectorAll('[data-jump]');
  function show(index, focus) {
    if (timer) window.clearTimeout(timer);
    deck.classList.remove('is-animating');
    current = Math.max(0, Math.min(cards.length - 1, index));
    for (var i = 0; i < cards.length; i++) {
      cards[i].hidden = i !== current;
      cards[i].style.transform = '';
    }
    stage.style.height = cards[current].offsetHeight + 'px';
    neighbor = -1;
    moving = false;
    timer = null;
    position.textContent = (current + 1) + ' / ' + cards.length;
    prev.disabled = current === 0;
    next.disabled = current === cards.length - 1;
    for (var j = 0; j < links.length; j++) {
      if (Number(links[j].getAttribute('data-jump')) === current) links[j].setAttribute('aria-current', 'step');
      else links[j].removeAttribute('aria-current');
    }
    if (focus) cards[current].focus();
  }
  function prepare(index, direction) {
    if (neighbor >= 0 && neighbor !== index) cards[neighbor].hidden = true;
    neighbor = index;
    cards[index].hidden = false;
    cards[index].style.transform = 'translate3d(' + direction * (stage.clientWidth + 12) + 'px,0,0)';
  }
  function moveTo(index, focus, drag) {
    if (moving) return;
    index = Math.max(0, Math.min(cards.length - 1, index));
    if (index === current && !drag) return;
    var direction = index > current ? 1 : -1;
    if (index !== current && neighbor !== index) prepare(index, direction);
    moving = true;
    var targetHeight = cards[index].offsetHeight;
    stage.offsetWidth;
    deck.classList.add('is-animating');
    stage.style.height = targetHeight + 'px';
    cards[current].style.transform = 'translate3d(' + (index === current ? 0 : -direction * (stage.clientWidth + 12)) + 'px,0,0)';
    if (neighbor >= 0) cards[neighbor].style.transform = 'translate3d(' + (index === current ? (neighbor > current ? 1 : -1) * (stage.clientWidth + 12) : 0) + 'px,0,0)';
    prev.disabled = true;
    next.disabled = true;
    timer = window.setTimeout(function () { show(index, focus); }, reducedMotion.matches ? 0 : 280);
  }
  var touchStart = null;
  stage.addEventListener('touchstart', function (event) {
    touchStart = !moving && event.touches.length === 1 ? { x: event.touches[0].clientX, y: event.touches[0].clientY } : null;
  }, { passive: true });
  stage.addEventListener('touchmove', function (event) {
    if (!touchStart || moving || event.touches.length !== 1) return;
    var dx = event.touches[0].clientX - touchStart.x;
    var dy = event.touches[0].clientY - touchStart.y;
    if (Math.abs(dy) > Math.abs(dx) && Math.abs(dy) > 8) { touchStart = null; show(current, false); return; }
    if (Math.abs(dx) < 8) return;
    var direction = dx < 0 ? 1 : -1;
    var target = current + direction;
    var inBounds = target >= 0 && target < cards.length;
    if (inBounds) prepare(target, direction);
    else if (neighbor >= 0) { cards[neighbor].hidden = true; neighbor = -1; }
    var offset = Math.sign(dx) * Math.min(inBounds ? Math.abs(dx) : Math.abs(dx) * .18, inBounds ? stage.clientWidth : 28);
    cards[current].style.transform = 'translate3d(' + offset + 'px,0,0)';
    if (inBounds) cards[target].style.transform = 'translate3d(' + (direction * (stage.clientWidth + 12) + offset) + 'px,0,0)';
  }, { passive: true });
  stage.addEventListener('touchend', function (event) {
    if (!touchStart || moving) return;
    var touch = event.changedTouches[0];
    var dx = touch.clientX - touchStart.x;
    var dy = touch.clientY - touchStart.y;
    touchStart = null;
    moveTo(Math.abs(dx) > 48 && Math.abs(dx) > Math.abs(dy) ? current + (dx < 0 ? 1 : -1) : current, false, dx);
  }, { passive: true });
  stage.addEventListener('touchcancel', function () { touchStart = null; show(current, false); }, { passive: true });
  prev.addEventListener('click', function () { moveTo(current - 1, false, 0); });
  next.addEventListener('click', function () { moveTo(current + 1, false, 0); });
  document.addEventListener('keydown', function (event) {
    if (event.altKey || event.ctrlKey || event.metaKey) return;
    if (event.key === 'ArrowLeft') moveTo(current - 1, false, 0);
    if (event.key === 'ArrowRight') moveTo(current + 1, false, 0);
  });
  for (var j = 0; j < links.length; j++) {
    links[j].addEventListener('click', function (event) {
      event.preventDefault();
      moveTo(Number(this.getAttribute('data-jump')), true, 0);
    });
  }
  nav.hidden = false;
  deck.classList.add('is-paged');
  show(0, false);
  if ('ResizeObserver' in window) {
    var observer = new ResizeObserver(function () { if (!moving) stage.style.height = cards[current].offsetHeight + 'px'; });
    for (var k = 0; k < cards.length; k++) observer.observe(cards[k]);
  }
  window.addEventListener('resize', function () { if (!moving) stage.style.height = cards[current].offsetHeight + 'px'; });
  window.addEventListener('pageshow', function () {
    show(0, false);
    window.requestAnimationFrame(function () {
      var root = document.documentElement;
      root.style.scrollBehavior = 'auto';
      window.scrollTo(0, 0);
      root.style.removeProperty('scroll-behavior');
    });
  });
})();
