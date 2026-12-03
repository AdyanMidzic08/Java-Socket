const form = document.getElementById('tester');
const methodInput = document.getElementById('method');
const pathInput = document.getElementById('path');
const output = document.getElementById('output');

async function sendRequest(method, path) {
    output.textContent = `${method} ${path} …`;
    try {
        const response = await fetch(path, { method, cache: 'no-store' });
        const headers = [...response.headers].map(([name, value]) => `${name}: ${value}`).join('\n');
        const body = await response.text();
        output.className = response.ok ? 'ok' : 'err';
        output.textContent = `${method} ${path}\n\n${response.status} ${response.statusText}\n${headers}\n\n${body.slice(0, 500)}`;
    } catch (error) {
        output.className = 'err';
        output.textContent = `Fehler: ${error.message}`;
    }
}

form.addEventListener('submit', event => {
    event.preventDefault();
    sendRequest(methodInput.value, pathInput.value);
});

document.querySelectorAll('.presets button').forEach(button => {
    button.addEventListener('click', () => {
        methodInput.value = button.dataset.method;
        pathInput.value = button.dataset.path;
        sendRequest(button.dataset.method, button.dataset.path);
    });
});
