window.addEventListener('load', function () {
  let img = document.getElementById('theImage');
  if (!img) img = document.querySelector('.image-wrapper img');
  if (!img) img = document.querySelector('img');
  if (!img) return;

  const parent = img.parentElement;
  if (parent) {
    const cs = window.getComputedStyle(parent);
    if (cs.position === 'static' || !cs.position) {
      parent.style.position = 'relative';
    }
    if (!parent.style.display) parent.style.display = 'inline-block';
  }

  let canvas = document.getElementById('annotationCanvas');
  if (!canvas) {
    canvas = document.createElement('canvas');
    canvas.id = 'annotationCanvas';
    canvas.style.position = 'absolute';
    canvas.style.left = '0';
    canvas.style.top = '0';
    canvas.style.zIndex = '999';
    canvas.style.cursor = 'crosshair';
    if (parent) parent.appendChild(canvas);
    else img.parentNode.insertBefore(canvas, img.nextSibling);
  }

  const ctx = canvas.getContext('2d');

  const bboxFields = ['bboxX','bboxY','bboxWidth','bboxHeight'];
  bboxFields.forEach(name => {
    const byId = document.getElementById(name);
    const byNameAll = Array.from(document.querySelectorAll('[name="' + name + '"]'));

    let hidden = document.getElementById(name) || document.querySelector('input[type="hidden"][name="' + name + '"]');
    if (!hidden) {
      const forms = document.getElementsByTagName('form');
      hidden = document.createElement('input');
      hidden.type = 'hidden';
      hidden.name = name;
      hidden.id = name;
      if (forms.length > 0) forms[0].appendChild(hidden);
      else document.body.appendChild(hidden);
    }

    if (byId && !(byId.tagName === 'INPUT' && byId.type === 'hidden')) {
      byId.parentNode.removeChild(byId);
    }
    byNameAll.forEach(el => {
      if (!(el.tagName === 'INPUT' && el.type === 'hidden')) {
        el.parentNode.removeChild(el);
      }
    });
  });

  function resizeCanvas() {
    const w = img.clientWidth;
    const h = img.clientHeight;
    if (w === 0 || h === 0) return;

    const parentRect = parent ? parent.getBoundingClientRect() : { left: 0, top: 0 };
    const imgRect = img.getBoundingClientRect();
    const left = imgRect.left - parentRect.left;
    const top = imgRect.top - parentRect.top;
    canvas.style.left = left + 'px';
    canvas.style.top = top + 'px';

    const ratio = window.devicePixelRatio || 1;
    canvas.style.width = w + 'px';
    canvas.style.height = h + 'px';
    canvas.width = Math.round(w * ratio);
    canvas.height = Math.round(h * ratio);
    ctx.setTransform(ratio, 0, 0, ratio, 0, 0);
    ctx.clearRect(0, 0, canvas.width, canvas.height);
  }

  if (img.complete) resizeCanvas();
  img.addEventListener('load', resizeCanvas);
  window.addEventListener('resize', resizeCanvas);

  let isDown = false;
  let startX = 0;
  let startY = 0;
  let curRect = null;
  let activePointerId = null;
  let rafId = null;

  function getPos(e) {
    const rect = canvas.getBoundingClientRect();
    const clientX = (e.clientX !== undefined) ? e.clientX : (e.touches ? e.touches[0].clientX : 0);
    const clientY = (e.clientY !== undefined) ? e.clientY : (e.touches ? e.touches[0].clientY : 0);
    return { x: clientX - rect.left, y: clientY - rect.top };
  }

  function clearCanvas() {
    ctx.save();
    ctx.setTransform(1, 0, 0, 1, 0, 0);
    ctx.clearRect(0, 0, canvas.width, canvas.height);
    ctx.restore();
  }

  function drawRect(x, y, w, h) {
    if (w === 0 || h === 0) return;
    ctx.beginPath();
    ctx.strokeStyle = 'red';
    ctx.lineWidth = 2;
    ctx.rect(x, y, w, h);
    ctx.stroke();
  }

  function scheduleRender() {
    if (rafId) return;
    rafId = requestAnimationFrame(function () {
      rafId = null;
      clearCanvas();
      if (curRect) drawRect(curRect.x, curRect.y, curRect.w, curRect.h);
    });
  }

  canvas.addEventListener('pointerdown', function (e) {
    e.preventDefault();
    try { canvas.setPointerCapture(e.pointerId); } catch (err) {}
    activePointerId = e.pointerId;
    const p = getPos(e);
    isDown = true;
    startX = p.x;
    startY = p.y;
    curRect = { x: startX, y: startY, w: 0, h: 0 };
    scheduleRender();
  });

  canvas.addEventListener('pointermove', function (e) {
    if (!isDown || e.pointerId !== activePointerId) return;
    const p = getPos(e);
    const bx = Math.min(startX, p.x);
    const by = Math.min(startY, p.y);
    const bw = Math.abs(p.x - startX);
    const bh = Math.abs(p.y - startY);
    curRect = { x: bx, y: by, w: bw, h: bh };
    scheduleRender();
  });

  function finish(e) {
    if (!isDown) return;
    try { if (e && e.pointerId !== undefined) canvas.releasePointerCapture(e.pointerId); } catch (err) {}
    isDown = false;
    activePointerId = null;
    if (!curRect) return;

    const bx = Math.round(curRect.x);
    const by = Math.round(curRect.y);
    const bw = Math.round(curRect.w);
    const bh = Math.round(curRect.h);

    function setField(idOrName, value) {
      const byId = document.getElementById(idOrName);
      if (byId) { byId.value = value; return; }
      const byName = document.querySelector('[name="' + idOrName + '"]');
      if (byName) { byName.value = value; return; }
    }

    setField('bboxX', bx);
    setField('bboxY', by);
    setField('bboxWidth', bw);
    setField('bboxHeight', bh);

    clearCanvas();
    drawRect(bx, by, bw, bh);
    curRect = null;
  }

  canvas.addEventListener('pointerup', finish);
  canvas.addEventListener('pointercancel', finish);
  canvas.addEventListener('lostpointercapture', finish);
});
