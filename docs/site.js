(() => {
  const stories = [...document.querySelectorAll('.stories details')];
  const screen = document.querySelector('#screen');
  const indicator = document.querySelector('#caption');
  const pager = document.querySelector('.pager');
  const frame = document.querySelector('.phone');
  let current = 0;

  function select(index) {
    current = (index + stories.length) % stories.length;
    const selected = stories[current];
    for (const story of stories) story.open = story === selected;
    const {image, alt} = selected.dataset;
    screen.alt = alt;
    screen.src = 'assets/' + image + '.png';
    indicator.textContent = (current + 1) + ' / ' + stories.length;
    indicator.setAttribute('aria-label', selected.querySelector('summary').textContent);
  }

  stories.forEach((item, index) => {
    const trigger = item.querySelector('summary');
    trigger.setAttribute('aria-controls', 'screen');
    trigger.addEventListener('click', e => {
      if (item.open) return;
      e.preventDefault();
      select(index);
    });
  });
  pager.hidden = false;
  document.querySelector('#prev').addEventListener('click', () => select(current - 1));
  document.querySelector('#forward').addEventListener('click', () => select(current + 1));

  let start;
  frame.addEventListener('touchstart', e => {
    start = e.touches.length === 1 ? e.touches[0] : undefined;
  }, {passive:true});
  frame.addEventListener('touchend', e => {
    if (!start) return;
    const dx = e.changedTouches[0].clientX - start.clientX;
    const dy = e.changedTouches[0].clientY - start.clientY;
    if (Math.abs(dx) > 48 && Math.abs(dx) > Math.abs(dy)*1.4) select(current + (dx<0 ? 1 : -1));
    start = undefined;
  }, {passive:true});

  const guide = document.querySelector('#install');
  const revealGuide = () => {
    guide.open = true;
    guide.querySelector('summary').focus({preventScroll:true});
  };
  document.querySelector('[data-guide]').addEventListener('click', revealGuide);
  if (location.hash === '#install') revealGuide();
  addEventListener('hashchange', () => { if (location.hash === '#install') revealGuide() });
})();
