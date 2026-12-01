// ---------- Bienvenida: elegir dificultad y comenzar la partida ----------

const btnStart = document.getElementById('btn-start');

if (btnStart) {
    btnStart.addEventListener('click', async () => {
        const elegida = document.querySelector('input[name="difficulty"]:checked');
        if (!elegida) {
            Swal.fire('Espera', 'Elige una dificultad primero', 'warning');
            return;
        }

        // Si ya hay una partida, avisar que se pierde el progreso
        if (btnStart.dataset.enCurso === 'true') {
            const confirmacion = await Swal.fire({
                title: '¿Empezar una partida nueva?',
                text: 'Perderás el progreso de tu partida actual.',
                icon: 'question',
                showCancelButton: true,
                confirmButtonText: 'Sí, empezar de nuevo',
                cancelButtonText: 'Cancelar',
                confirmButtonColor: '#2e7d32'
            });
            if (!confirmacion.isConfirmed) return;
        }

        try {
            const response = await fetch('/api/game/start', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ difficulty: elegida.value })
            });
            const data = await response.json();

            if (data.success) {
                window.location.href = data.redirect;
            } else {
                Swal.fire('Ups', data.message || 'No se pudo iniciar la partida', 'error');
            }
        } catch (e) {
            Swal.fire('Error', 'No se pudo conectar con el servidor', 'error');
        }
    });
}

// ---------- Nivel: responder ----------

const nivelEl = document.getElementById('nivel-actual');

if (nivelEl) {
    const nivelActual = parseInt(nivelEl.dataset.nivel);
    const input = document.getElementById('answer-input');
    const btnSubmit = document.getElementById('btn-submit');

    btnSubmit.addEventListener('click', async () => {
        const respuesta = input.value.trim();

        if (!respuesta) {
            Swal.fire('Espera', 'Escribe una respuesta primero', 'warning');
            return;
        }

        btnSubmit.disabled = true;
        let data;
        try {
            const response = await fetch('/api/answer', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ level_number: nivelActual, answer: respuesta })
            });
            data = await response.json();
        } catch (e) {
            btnSubmit.disabled = false;
            Swal.fire('Error', 'No se pudo conectar con el servidor', 'error');
            return;
        }

        if (data.success) {
            if (data.finished) {
                await Swal.fire('¡Ganaste!', '¡Completaste todos los niveles!', 'success');
            } else {
                await Swal.fire('¡Correcto!', '¡Avanzas al siguiente nivel!', 'success');
            }
            window.location.href = data.redirect;
            return;
        }

        if (data.gameOver) {
            await Swal.fire({
                title: '¡Perdiste!',
                text: 'Se acabaron los intentos. Elige la dificultad y vuelve a intentarlo.',
                icon: 'error',
                confirmButtonText: 'Volver a intentar',
                confirmButtonColor: '#d9534f'
            });
            window.location.href = data.redirect;
            return;
        }

        // Sin partida o nivel equivocado: el servidor dice a dónde ir
        if (data.redirect) {
            await Swal.fire('Ups', data.message, 'info');
            window.location.href = data.redirect;
            return;
        }

        // Respuesta incorrecta: los intentos los lleva el servidor
        btnSubmit.disabled = false;
        document.getElementById('lives-count').textContent = data.attemptsLeft;
        input.value = '';
        const palabra = data.attemptsLeft === 1 ? 'intento' : 'intentos';
        Swal.fire('Incorrecto', `Te queda${data.attemptsLeft === 1 ? '' : 'n'} ${data.attemptsLeft} ${palabra}`, 'error');
    });

    input.addEventListener('keypress', (e) => {
        if (e.key === 'Enter') btnSubmit.click();
    });
}
