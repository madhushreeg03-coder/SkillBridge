
const $ = s => document.querySelector(s);

let currentUser = null, currentChat = null, poller = null, allSkills = [];

async function api(url, method = 'GET', data = null) {
    const opt = { method, headers: { 'Content-Type': 'application/json' } };
    if (data) opt.body = JSON.stringify(data);

    const r = await fetch('/api' + url, opt);
    let out = {};
    try { out = await r.json(); } catch (e) {}

    if (!r.ok) throw new Error(out.error || 'Request failed');
    return out;
}

function toast(msg) {
    $('#toast').textContent = msg;
    $('#toast').classList.add('show');
    setTimeout(() => $('#toast').classList.remove('show'), 2500);
}

function escapeHtml(s) {
    return String(s ?? '').replace(/[&<>"']/g, c => ({
        '&': '&amp;',
        '<': '&lt;',
        '>': '&gt;',
        '"': '&quot;',
        "'": '&#39;'
    }[c]));
}

// Format Gemini Markdown responses safely
function formatAssistantMarkdown(raw) {
    const lines = String(raw ?? '')
        .replace(/\r\n?/g, '\n')
        .replace(/&#x20;|&#32;/gi, ' ')
        .replace(/\\([\\`*_{}\[\]()#+.!|>~-])/g, '$1')
        .split('\n');

    function inlineFormat(text) {
        let value = escapeHtml(text);

        value = value.replace(/`([^`]+)`/g, '<code>$1</code>');
        value = value.replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>');
        value = value.replace(/__(.+?)__/g, '<strong>$1</strong>');
        value = value.replace(/\*(.+?)\*/g, '<em>$1</em>');
        value = value.replace(/_(.+?)_/g, '<em>$1</em>');

        return value;
    }

    let html = '';
    let paragraph = [];
    let listType = null;
    let codeMode = false;
    let codeLines = [];

    function closeList() {
        if (listType) {
            html += listType === 'ol' ? '</ol>' : '</ul>';
            listType = null;
        }
    }

    function flushParagraph() {
        if (paragraph.length) {
            html += '<p>' + paragraph.map(inlineFormat).join(' ') + '</p>';
            paragraph = [];
        }
    }

    for (const line of lines) {
        if (line.trim().startsWith('```')) {
            flushParagraph();
            closeList();

            if (codeMode) {
                html += '<pre><code>' +
                    escapeHtml(codeLines.join('\n')) +
                    '</code></pre>';
                codeLines = [];
                codeMode = false;
            } else {
                codeMode = true;
            }
            continue;
        }

        if (codeMode) {
            codeLines.push(line);
            continue;
        }

        const heading = line.match(/^(#{1,6})\s+(.+)/);

        if (heading) {
            flushParagraph();
            closeList();

            const level = heading[1].length;
            html += `<h${level}>${inlineFormat(heading[2])}</h${level}>`;
            continue;
        }

        const bullet = line.match(/^\s*[-*+]\s+(.+)/);
        const numbered = line.match(/^\s*\d+[.)]\s+(.+)/);

        if (bullet || numbered) {
            flushParagraph();

            const type = bullet ? 'ul' : 'ol';

            if (listType !== type) {
                closeList();
                html += type === 'ul' ? '<ul>' : '<ol>';
                listType = type;
            }

            html += `<li>${inlineFormat((bullet || numbered)[1])}</li>`;
            continue;
        }

        if (!line.trim()) {
            flushParagraph();
            closeList();
            continue;
        }

        paragraph.push(line.trim());
    }

    flushParagraph();
    closeList();

    if (codeMode) {
        html += '<pre><code>' +
            escapeHtml(codeLines.join('\n')) +
            '</code></pre>';
    }

    return html;
}

function showAuth() {
    if (poller) clearInterval(poller);
    currentChat = null;
    $('#authView').classList.remove('hidden');
    $('#appView').classList.add('hidden');
    $('#navUser').innerHTML = '';
}

function showApp(user) {
    currentUser = user;
    $('#authView').classList.add('hidden');
    $('#appView').classList.remove('hidden');
    $('#studentName').textContent = user.name;

    $('#navUser').innerHTML = `<button id="logoutBtn" class="secondary">Log out</button>`;
    $('#logoutBtn').onclick = logout;

    loadBrowse();
    loadRequests();
    loadIncoming();
    loadChats();
}

async function logout() {
    try { await api('/logout', 'POST'); } catch (e) {}
    showAuth();
    toast('You have logged out.');
}

document.querySelectorAll('.tab').forEach(b => b.onclick = () => {
    document.querySelectorAll('.tab').forEach(x => x.classList.toggle('active', x === b));
    $('#loginForm').classList.toggle('hidden', b.dataset.tab !== 'login');
    $('#registerForm').classList.toggle('hidden', b.dataset.tab !== 'register');
    $('#authMessage').textContent = '';
});

$('#loginForm').onsubmit = async e => {
    e.preventDefault();
    const f = new FormData(e.target);

    try {
        const u = await api('/login', 'POST', Object.fromEntries(f));
        showApp(u);
    } catch (err) {
        $('#authMessage').textContent = err.message;
    }
};

$('#registerForm').onsubmit = async e => {
    e.preventDefault();
    const f = new FormData(e.target);

    try {
        const u = await api('/register', 'POST', Object.fromEntries(f));
        showApp(u);
    } catch (err) {
        $('#authMessage').textContent = err.message;
    }
};

document.querySelectorAll('.dash-tab').forEach(b => b.onclick = () => switchView(b.dataset.view));

function switchView(v) {
    document.querySelectorAll('.dash-tab').forEach(b =>
        b.classList.toggle('active', b.dataset.view === v)
    );

    document.querySelectorAll('.view').forEach(x => x.classList.add('hidden'));
    $('#' + v + 'View').classList.remove('hidden');

    if (v === 'browse') loadBrowse();
    if (v === 'requests') loadRequests();
    if (v === 'incoming') loadIncoming();
    if (v === 'chats') loadChats();
}

async function loadBrowse() {
    try {
        allSkills = await api('/skills');
        $('#skillCount').textContent = allSkills.length;
        renderSkills(allSkills);
    } catch (e) {
        toast(e.message);
    }
}

function renderSkills(items) {
    $('#skillsGrid').innerHTML = items.length
        ? items.map(s => `
            <article class="skill-card">
                <h3>${escapeHtml(s.name)}</h3>
                <p>${escapeHtml(s.description)}</p>
                <div class="owner">Taught by <b>${escapeHtml(s.ownerName)}</b></div>
                <button class="primary" onclick="requestSkill(${s.id})">Request to learn</button>
            </article>
        `).join('')
        : '<div class="empty">No skills are available yet. Be the first to post one!</div>';
}

$('#searchSkills').oninput = e => {
    const q = e.target.value.toLowerCase();

    renderSkills(allSkills.filter(s =>
        (s.name + ' ' + s.description + ' ' + s.ownerName).toLowerCase().includes(q)
    ));
};

async function requestSkill(id) {
    try {
        await api('/requests', 'POST', { skillId: id });
        toast('Learning request sent privately.');
        loadRequests();
    } catch (e) {
        toast(e.message);
    }
}

$('#skillForm').onsubmit = async e => {
    e.preventDefault();
    const f = new FormData(e.target);

    try {
        await api('/skills', 'POST', Object.fromEntries(f));
        e.target.reset();
        $('#skillMessage').textContent = 'Your skill has been published!';
        toast('Skill posted');
        loadBrowse();
    } catch (err) {
        $('#skillMessage').textContent = err.message;
    }
};

async function loadRequests() {
    try {
        const list = await api('/requests/mine');

        $('#myRequests').innerHTML = list.length
            ? list.map(r => `
                <div class="request-card">
                    <div>
                        <b>${escapeHtml(r.skillName)}</b>
                        <p>Skill owner: ${escapeHtml(r.ownerName)}</p>
                    </div>
                    <span class="status ${escapeHtml(r.status)}">${escapeHtml(r.status)}</span>
                </div>
            `).join('')
            : '<div class="empty">You have not requested any skills yet.</div>';
    } catch (e) {}
}

async function loadIncoming() {
    try {
        const list = await api('/requests/incoming');

        $('#incomingRequests').innerHTML = list.length
            ? list.map(r => `
                <div class="request-card">
                    <div>
                        <b>${escapeHtml(r.requesterName)}</b>
                        <p>Wants to learn: ${escapeHtml(r.skillName)}</p>
                    </div>
                    <div class="actions">
                        ${r.status === 'PENDING'
                            ? `<button class="primary" onclick="decide(${r.id},'ACCEPTED')">Accept</button>
                               <button class="secondary" onclick="decide(${r.id},'REJECTED')">Reject</button>`
                            : `<span class="status ${escapeHtml(r.status)}">${escapeHtml(r.status)}</span>`
                        }
                    </div>
                </div>
            `).join('')
            : '<div class="empty">No one has requested your skills yet.</div>';
    } catch (e) {}
}

async function decide(id, status) {
    try {
        await api(`/requests/${id}/status`, 'POST', { status });
        toast('Request ' + status.toLowerCase());
        loadIncoming();
        loadChats();
    } catch (e) {
        toast(e.message);
    }
}

async function loadChats() {
    try {
        const list = await api('/chats');

        $('#chatList').innerHTML = list.length
            ? list.map(r => `
                <div class="request-card">
                    <div>
                        <b>${escapeHtml(r.skillName)}</b>
                        <p>${r.requesterId === currentUser.id
                            ? 'Skill owner: ' + escapeHtml(r.ownerName)
                            : 'Learner: ' + escapeHtml(r.requesterName)}
                        </p>
                    </div>
                    <button class="primary" onclick="openChat(${r.id},'${escapeHtml(r.skillName)}')">Open chat</button>
                </div>
            `).join('')
            : '<div class="empty">Accepted requests will appear here. Chat is unlocked only after acceptance.</div>';
    } catch (e) {}
}

async function openChat(id, title) {
    currentChat = id;
    $('#chatBox').classList.remove('hidden');
    $('#chatTitle').textContent = title + ' · Private chat';

    await refreshMessages();

    if (poller) clearInterval(poller);
    poller = setInterval(refreshMessages, 2000);

    $('#chatBox').scrollIntoView({ behavior: 'smooth', block: 'nearest' });
}

$('#closeChat').onclick = () => {
    if (poller) clearInterval(poller);
    currentChat = null;
    $('#chatBox').classList.add('hidden');
};

async function refreshMessages() {
    if (!currentChat) return;

    try {
        const list = await api(`/chats/${currentChat}/messages`);
        const el = $('#messages');

        const old = el.scrollTop;
        const near = el.scrollHeight - el.clientHeight - old < 80;

        el.innerHTML = list.map(m => `
            <div class="bubble ${m.senderId === currentUser.id ? 'mine' : ''}">
                ${escapeHtml(m.body)}
                <small>${escapeHtml(m.senderName)} · ${escapeHtml(m.createdAt || '')}</small>
            </div>
        `).join('') || '<div class="empty">Start the conversation with a friendly hello.</div>';

        if (near) el.scrollTop = el.scrollHeight;
    } catch (e) {
        toast(e.message);
        if (poller) clearInterval(poller);
    }
}

$('#messageForm').onsubmit = async e => {
    e.preventDefault();
    if (!currentChat) return;

    const input = e.target.elements.body;
    const body = input.value.trim();
    if (!body) return;

    try {
        await api(`/chats/${currentChat}/messages`, 'POST', { body });
        input.value = '';
        await refreshMessages();
    } catch (err) {
        toast(err.message);
    }
};

(async () => {
    try {
        const u = await api('/me');
        showApp(u);
    } catch (e) {
        showAuth();
    }
})();

// SkillBridge Gemini-powered learning assistant
$('#assistantForm').onsubmit = async e => {
    e.preventDefault();

    const input = e.target.elements.question;
    const question = input.value.trim();
    if (!question) return;

    const box = $('#assistantMessages');

    box.insertAdjacentHTML('beforeend', `
        <div class="assistant-bubble user">
            <b>You</b>
            <p>${escapeHtml(question)}</p>
        </div>
    `);

    input.value = '';

    const pending = document.createElement('div');
    pending.className = 'assistant-bubble bot';
    pending.innerHTML = '<b>SkillBridge Assistant</b><p>Preparing an answer...</p>';

    box.appendChild(pending);
    box.scrollTop = box.scrollHeight;

    try {
        const result = await api('/ai/chat', 'POST', { question });

        pending.innerHTML = `
            <b>SkillBridge Assistant</b>
            <div class="assistant-answer">
                ${formatAssistantMarkdown(result.answer)}
            </div>
        `;
    } catch (err) {
        pending.textContent = err.message;
    }

    box.scrollTop = box.scrollHeight;
};

// AI-generated roadmap
$('#roadmapForm').onsubmit = async e => {
    e.preventDefault();

    const form = {
        skill: e.target.elements.skill.value.trim()
    };

    const resultBox = $('#roadmapResult');
    resultBox.innerHTML = '<p class="muted">Creating your roadmap...</p>';

    try {
        const plan = await api('/ai/roadmap', 'POST', form);

        resultBox.innerHTML = `
            <h3>${escapeHtml(plan.skill)} learning plan</h3>
            <p class="muted">
                ${escapeHtml(plan.durationDays)} suggested learning days · Generated for your current skill
            </p>
            <div class="roadmap-steps">
                ${plan.steps.map(step => `
                    <article class="roadmap-step">
                        <span class="step-number">${escapeHtml(step.step)}</span>
                        <div>
                            <b>${escapeHtml(step.topic)}</b>
                            <p>${escapeHtml(step.practice)}</p>
                            <small>Suggested time: ${escapeHtml(step.suggestedDays)} days</small>
                        </div>
                    </article>
                `).join('')}
            </div>
            <p class="roadmap-note">${escapeHtml(plan.note)}</p>
        `;
    } catch (err) {
        resultBox.textContent = err.message;
    }
};
