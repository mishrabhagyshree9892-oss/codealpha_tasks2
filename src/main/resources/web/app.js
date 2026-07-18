// ── State ──────────────────────────────────────────────────────────────────
let questionCount = 1;
let currentTab    = 'chat';
let isWaiting     = false;

// ── Init ───────────────────────────────────────────────────────────────────
document.addEventListener('DOMContentLoaded', () => {
  // Set welcome message time
  const el = document.getElementById('welcome-time');
  if (el) el.textContent = formatTime(new Date());

  // Keyboard: Enter to send (Shift+Enter = new line)
  const inp = document.getElementById('chat-input');
  if (inp) {
    inp.addEventListener('keydown', e => {
      if (e.key === 'Enter' && !e.shiftKey) {
        e.preventDefault();
        sendMessage();
      }
    });
    // Auto-resize textarea
    inp.addEventListener('input', () => {
      inp.style.height = 'auto';
      inp.style.height = Math.min(inp.scrollHeight, 130) + 'px';
    });
  }

  loadFooterCount();
});

// ── Tab Switching ───────────────────────────────────────────────────────────
function switchTab(tab) {
  currentTab = tab;
  document.getElementById('panel-chat').classList.toggle('hidden', tab !== 'chat');
  document.getElementById('panel-train').classList.toggle('hidden', tab !== 'train');

  document.getElementById('tab-chat').classList.toggle('active', tab === 'chat');
  document.getElementById('tab-train').classList.toggle('active', tab === 'train');

  document.getElementById('tab-chat').setAttribute('aria-selected', tab === 'chat');
  document.getElementById('tab-train').setAttribute('aria-selected', tab === 'train');

  if (tab === 'train') loadIntents();
}

// ── Chat: Send Message ──────────────────────────────────────────────────────
async function sendMessage() {
  if (isWaiting) return;
  const inp = document.getElementById('chat-input');
  const text = inp.value.trim();
  if (!text) return;

  inp.value = '';
  inp.style.height = 'auto';

  appendUserMessage(text);
  showTyping(true);
  isWaiting = true;

  try {
    const res  = await fetch(`/api/chat?message=${encodeURIComponent(text)}`);
    const data = await res.json();
    showTyping(false);
    appendBotMessage(data);
    updateDiagnostics(data);
  } catch (err) {
    showTyping(false);
    appendBotMessage({
      answer: '⚠️ Could not reach the server. Please make sure the Java backend is running on port 8080.',
      matchType: 'fallback', matchedQuestion: null, confidence: 0,
      category: null, processedTokens: []
    });
  } finally {
    isWaiting = false;
  }
}

function quickSend(text) {
  const inp = document.getElementById('chat-input');
  inp.value = text;
  sendMessage();
}

// ── Chat: Append Messages ───────────────────────────────────────────────────
function appendUserMessage(text) {
  const messages = document.getElementById('messages');
  const div = document.createElement('div');
  div.className = 'message user-message';
  div.innerHTML = `
    <div class="avatar user-avatar" aria-hidden="true">🧑</div>
    <div class="message-body">
      <div class="message-bubble">${escapeHtml(text)}</div>
      <div class="message-meta">
        <span class="timestamp">${formatTime(new Date())}</span>
      </div>
    </div>
  `;
  messages.appendChild(div);
  scrollToBottom();
}

function appendBotMessage(data) {
  const messages = document.getElementById('messages');
  const div = document.createElement('div');
  div.className = 'message bot-message';

  const badgeClass = data.matchType === 'rule' ? 'rule' : data.matchType === 'ml' ? 'ml' : 'fallback';
  const badgeLabel = data.matchType === 'rule' ? 'Rule Match' : data.matchType === 'ml' ? 'ML Match' : 'Fallback';
  const confText   = data.matchType !== 'fallback' ? `Confidence: ${Math.round(data.confidence * 100)}%` : '';

  div.innerHTML = `
    <div class="avatar bot-avatar" aria-hidden="true">🤖</div>
    <div class="message-body">
      <div class="message-bubble">${escapeHtml(data.answer)}</div>
      <div class="message-meta">
        <span class="match-badge ${badgeClass}">${badgeLabel}</span>
        ${confText ? `<span class="confidence-text">${confText}</span>` : ''}
        <span class="timestamp">${formatTime(new Date())}</span>
      </div>
    </div>
  `;
  messages.appendChild(div);
  scrollToBottom();
}

// ── Diagnostics Panel ───────────────────────────────────────────────────────
function updateDiagnostics(data) {
  document.getElementById('diag-empty').classList.add('hidden');
  const diag = document.getElementById('diag-content');
  diag.classList.remove('hidden');

  // Match type badge
  const badgeClass = data.matchType === 'rule' ? 'rule' : data.matchType === 'ml' ? 'ml' : 'fallback';
  const badgeLabel = data.matchType === 'rule' ? 'Rule Match' : data.matchType === 'ml' ? 'ML Match' : 'Fallback';
  document.getElementById('diag-match-type').innerHTML =
    `<span class="match-badge ${badgeClass}">${badgeLabel}</span>`;

  // Confidence bar
  const pct = Math.round((data.confidence || 0) * 100);
  document.getElementById('diag-conf-bar').style.width = pct + '%';
  document.getElementById('diag-conf-pct').textContent  = pct + '%';

  // Stemmed tokens
  const tokensEl = document.getElementById('diag-tokens');
  if (data.processedTokens && data.processedTokens.length > 0) {
    tokensEl.innerHTML = data.processedTokens
      .map(t => `<span class="token-chip">${escapeHtml(t)}</span>`)
      .join('');
  } else {
    tokensEl.innerHTML = '<span style="color:var(--clr-text-muted);font-size:0.75rem">—</span>';
  }

  // Matched question
  const mqWrap = document.getElementById('diag-matched-q-wrap');
  if (data.matchedQuestion) {
    document.getElementById('diag-matched-q').textContent = '"' + data.matchedQuestion + '"';
    mqWrap.classList.remove('hidden');
  } else {
    mqWrap.classList.add('hidden');
  }

  // Category
  const catWrap = document.getElementById('diag-category-wrap');
  if (data.category) {
    document.getElementById('diag-category').textContent = data.category;
    catWrap.classList.remove('hidden');
  } else {
    catWrap.classList.add('hidden');
  }
}

function clearDiagnostics() {
  document.getElementById('diag-empty').classList.remove('hidden');
  document.getElementById('diag-content').classList.add('hidden');
}

// ── Training Center ─────────────────────────────────────────────────────────
let questionRows = [{ id: 0, shown: true }];

function addQuestion() {
  const list = document.getElementById('questions-list');
  const idx  = questionCount++;
  const row  = document.createElement('div');
  row.className = 'question-row';
  row.id = `q-row-${idx}`;
  row.innerHTML = `
    <input type="text" class="form-input q-input" id="q-${idx}" 
           placeholder="Question variation ${idx + 1}" />
    <button type="button" class="q-remove-btn" onclick="removeQuestion(${idx})" aria-label="Remove question">✕</button>
  `;
  list.appendChild(row);

  // Show remove buttons on all rows when count > 1
  updateRemoveBtns();
}

function removeQuestion(idx) {
  const row = document.getElementById(`q-row-${idx}`);
  if (row) row.remove();
  updateRemoveBtns();
}

function updateRemoveBtns() {
  const rows = document.querySelectorAll('.question-row');
  rows.forEach((row, i) => {
    const btn = row.querySelector('.q-remove-btn');
    if (btn) btn.classList.toggle('hidden', rows.length <= 1);
  });
}

async function submitTraining(event) {
  event.preventDefault();
  const submitBtn = document.getElementById('train-submit-btn');
  submitBtn.disabled = true;
  submitBtn.textContent = 'Training…';

  const category = document.getElementById('train-category').value.trim();
  const answer   = document.getElementById('train-answer').value.trim();

  const qInputs   = document.querySelectorAll('.q-input');
  const questions = Array.from(qInputs)
    .map(el => el.value.trim())
    .filter(q => q.length > 0);

  if (!category || !answer || questions.length === 0) {
    showToast('error', 'Please fill in category, at least one question, and the answer.');
    submitBtn.disabled = false;
    submitBtn.innerHTML = '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><polyline points="20 6 9 17 4 12"/></svg> Train Bot';
    return;
  }

  try {
    const res = await fetch('/api/train', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        id: Date.now().toString(),
        category, questions, answer
      })
    });
    const data = await res.json();

    if (res.ok && data.success) {
      showToast('success', '✅ Intent saved and bot retrained successfully!');
      resetTrainForm();
      loadIntents();
      loadFooterCount();
    } else {
      showToast('error', '❌ ' + (data.error || 'Training failed.'));
    }
  } catch (err) {
    showToast('error', '⚠️ Could not reach the server. Is the backend running?');
  } finally {
    submitBtn.disabled = false;
    submitBtn.innerHTML = '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><polyline points="20 6 9 17 4 12"/></svg> Train Bot';
  }
}

function resetTrainForm() {
  document.getElementById('train-form').reset();
  const list = document.getElementById('questions-list');
  list.innerHTML = `
    <div class="question-row" id="q-row-0">
      <input type="text" class="form-input q-input" id="q-0" placeholder="Question variation 1" required />
      <button type="button" class="q-remove-btn hidden" onclick="removeQuestion(0)" aria-label="Remove question">✕</button>
    </div>
  `;
  questionCount = 1;
}

function showToast(type, msg) {
  const toast = document.getElementById('train-toast');
  toast.textContent = msg;
  toast.className = `train-toast ${type}`;
  setTimeout(() => { toast.classList.add('hidden'); }, 4000);
}

// ── Load & Display Intents ──────────────────────────────────────────────────
async function loadIntents() {
  const container = document.getElementById('intents-container');
  container.innerHTML = `
    <div class="loading-state">
      <div class="spinner"></div>
      <p>Loading intents…</p>
    </div>
  `;

  try {
    const res     = await fetch('/api/intents');
    const intents = await res.json();
    renderIntents(intents);
    updateFooterCount(intents.length);
  } catch (err) {
    container.innerHTML = '<p style="color:var(--clr-pink-1);font-size:0.8rem;padding:16px">Could not load intents. Is the backend running?</p>';
  }
}

function renderIntents(intents) {
  const container = document.getElementById('intents-container');
  if (!intents || intents.length === 0) {
    container.innerHTML = '<p style="color:var(--clr-text-muted);font-size:0.8rem;padding:16px">No intents found. Add some using the form!</p>';
    return;
  }

  container.innerHTML = '';
  intents.forEach((intent, idx) => {
    const card = document.createElement('div');
    card.className = 'intent-card';
    card.style.animationDelay = (idx * 50) + 'ms';
    card.innerHTML = `
      <div class="intent-card-top">
        <span class="intent-category-badge">${escapeHtml(intent.category || 'general')}</span>
        <button class="intent-delete-btn" onclick="deleteIntent('${escapeHtml(intent.id)}')" 
                title="Delete this intent" aria-label="Delete intent">
          🗑 Delete
        </button>
      </div>
      <div class="intent-questions">
        ${intent.questions.map(q => `<div class="intent-question">${escapeHtml(q)}</div>`).join('')}
      </div>
      <div class="intent-answer">${escapeHtml(intent.answer)}</div>
    `;
    container.appendChild(card);
  });
}

async function deleteIntent(id) {
  if (!confirm('Delete this intent and retrain the bot?')) return;
  try {
    const res  = await fetch(`/api/intents/${encodeURIComponent(id)}`, { method: 'DELETE' });
    const data = await res.json();
    if (data.success) {
      loadIntents();
      loadFooterCount();
    }
  } catch (err) {
    alert('Could not delete intent. Is the backend running?');
  }
}

// ── Footer ──────────────────────────────────────────────────────────────────
async function loadFooterCount() {
  try {
    const res     = await fetch('/api/intents');
    const intents = await res.json();
    updateFooterCount(intents.length);
  } catch {
    document.getElementById('footer-intent-count').textContent = 'Backend offline';
  }
}

function updateFooterCount(n) {
  document.getElementById('footer-intent-count').textContent = `${n} trained intents`;
}

// ── Utilities ───────────────────────────────────────────────────────────────
function showTyping(visible) {
  document.getElementById('typing-indicator').classList.toggle('hidden', !visible);
  if (visible) scrollToBottom();
}

function scrollToBottom() {
  const el = document.getElementById('messages');
  requestAnimationFrame(() => { el.scrollTop = el.scrollHeight; });
}

function formatTime(date) {
  return date.toLocaleTimeString('en-US', { hour: '2-digit', minute: '2-digit', hour12: true });
}

function escapeHtml(text) {
  if (!text) return '';
  return String(text)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#039;');
}
