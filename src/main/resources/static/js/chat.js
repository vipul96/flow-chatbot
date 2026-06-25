const API_URL = "/api/chat/message";

const chatWindow = document.getElementById("chat-window");
const optionsEl = document.getElementById("options");
const chatForm = document.getElementById("chat-form");
const messageInput = document.getElementById("message-input");
const sendBtn = document.getElementById("send-btn");
const restartBtn = document.getElementById("restart-btn");
const sessionLabel = document.getElementById("session-label");
const intentLabel = document.getElementById("intent-label");
const languageLabel = document.getElementById("language-label");
const languageSelect = document.getElementById("language-select");

let sessionId = null;
let isLoading = false;
let currentOptions = [];

updateSessionLabel();

if (chatWindow.childElementCount === 0) {
    appendMessage("system", "Type in English, Hindi, or Tamil. The bot will detect your language.");
}

chatForm.addEventListener("submit", (event) => {
    event.preventDefault();
    const message = messageInput.value.trim();
    if (!message || isLoading) {
        return;
    }
    messageInput.value = "";
    sendMessage(resolveOptionInput(message));
});

restartBtn.addEventListener("click", () => {
    sessionId = null;
    intentLabel.textContent = "";
    intentLabel.className = "";
    languageLabel.textContent = "";
    languageLabel.className = "";
    chatWindow.innerHTML = "";
    optionsEl.innerHTML = "";
    updateSessionLabel();
    startConversation("Hi");
});

async function startConversation(message) {
    appendMessage("system", "Starting conversation...");
    await sendMessage(message, { showUserMessage: false });
}

async function sendMessage(message, options = { showUserMessage: true }) {
    if (options.showUserMessage) {
        appendMessage("user", message);
    }

    setLoading(true);
    clearOptions();

    try {
        const response = await fetch(API_URL, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({
                sessionId: sessionId,
                message: message,
                language: languageSelect.value || null
            })
        });

        if (!response.ok) {
            const errorBody = await response.json().catch(() => ({}));
            throw new Error(errorBody.error || `Request failed (${response.status})`);
        }

        const data = await response.json();
        sessionId = data.sessionId;
        updateSessionLabel();

        if (data.message) {
            appendMessage("bot", data.message);
        }

        if (data.detectedIntent) {
            intentLabel.textContent = `Intent: ${data.detectedIntent}`;
            intentLabel.className = "intent-badge";
        }

        if (data.language) {
            const languageNames = { en: "English", hi: "Hindi", ta: "Tamil" };
            languageLabel.textContent = `Lang: ${languageNames[data.language] || data.language}`;
            languageLabel.className = "intent-badge";
        }

        renderOptions(data.options || []);

        if (data.completed) {
            appendMessage("system", "Thank you for using our service. Click Start over for a new conversation.");
            messageInput.placeholder = "Session ended";
            messageInput.disabled = true;
            sendBtn.disabled = true;
        } else {
            messageInput.disabled = false;
            sendBtn.disabled = false;
            messageInput.placeholder = data.options?.length
                ? "Or type option number / text..."
                : "Type your reply...";
            messageInput.focus();
        }
    } catch (error) {
        appendMessage("system", `Error: ${error.message}`);
    } finally {
        setLoading(false);
    }
}

function renderOptions(options) {
    clearOptions();
    currentOptions = options || [];
    currentOptions.forEach((option, index) => {
        const button = document.createElement("button");
        button.type = "button";
        button.className = "option-btn";
        button.textContent = `${index + 1}. ${option.label}`;
        button.addEventListener("click", () => {
            if (isLoading) {
                return;
            }
            sendMessage(option.label);
        });
        optionsEl.appendChild(button);
    });
}

function resolveOptionInput(message) {
    const trimmed = message.trim();
    const asNumber = Number(trimmed);
    if (
        trimmed !== "" &&
        Number.isInteger(asNumber) &&
        asNumber >= 1 &&
        asNumber <= currentOptions.length
    ) {
        return currentOptions[asNumber - 1].label;
    }
    return trimmed;
}

function appendMessage(role, text) {
    const systemNodes = chatWindow.querySelectorAll(".message.system");
    if (role !== "system" && systemNodes.length > 0) {
        const lastSystem = systemNodes[systemNodes.length - 1];
        if (lastSystem.textContent === "Starting conversation...") {
            lastSystem.remove();
        }
    }

    const el = document.createElement("div");
    el.className = `message ${role}`;
    el.textContent = text;
    chatWindow.appendChild(el);
    chatWindow.scrollTop = chatWindow.scrollHeight;
}

function clearOptions() {
    optionsEl.innerHTML = "";
    currentOptions = [];
}

function setLoading(loading) {
    isLoading = loading;
    sendBtn.disabled = loading;
    messageInput.disabled = loading;

    const existing = document.getElementById("typing-indicator");
    if (loading) {
        if (!existing) {
            const typing = document.createElement("div");
            typing.id = "typing-indicator";
            typing.className = "typing";
            typing.textContent = "Assistant is typing...";
            chatWindow.appendChild(typing);
            chatWindow.scrollTop = chatWindow.scrollHeight;
        }
    } else if (existing) {
        existing.remove();
    }
}

function updateSessionLabel() {
    if (!sessionId) {
        sessionLabel.textContent = "Session: new";
        return;
    }
    sessionLabel.textContent = `Session: ${sessionId.slice(0, 8)}...`;
}
