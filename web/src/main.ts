const img = document.getElementById(''frame'') as HTMLImageElement;
const fpsEl = document.getElementById(''fps'')!;
const resEl = document.getElementById(''res'')!;
const input = document.getElementById(''b64'') as HTMLInputElement;
const loadBtn = document.getElementById(''load'') as HTMLButtonElement;
const applyBtn = document.getElementById(''apply'') as HTMLButtonElement;

let lastTime = 0;
let frames = 0;
let fps = 0;

function updateStats() {
  const now = performance.now();
  frames++;
  if (now - lastTime >= 1000) {
    fps = frames;
    frames = 0;
    lastTime = now;
    fpsEl.textContent = String(fps);
  }
  if (img.naturalWidth && img.naturalHeight) {
    resEl.textContent = `${img.naturalWidth}x${img.naturalHeight}`;
  }
  requestAnimationFrame(updateStats);
}

function setImageFromDataURI(uri: string) {
  img.src = uri;
}

loadBtn.onclick = () => {
  // A tiny gray PNG as a stand-in for a processed frame (replace with sample)
  const sample = 'data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAA8AAAAPCAYAAAA71pVKAAAALUlEQVQokWP8////fwYsgBGMMEQlQEswGqgG0QwGQzEahgE1GkA0GQyGAgB9UQv6u0p5TwAAAABJRU5ErkJggg==';
  setImageFromDataURI(sample);
  input.value = sample;
};

applyBtn.onclick = () => {
  if (input.value.trim()) setImageFromDataURI(input.value.trim());
};

requestAnimationFrame(updateStats);
