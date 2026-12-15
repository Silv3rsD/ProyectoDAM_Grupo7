const API_BASE_URL = 'http://localhost:8080/api'; 

// --- Helpers de sesión ---
function getAuthToken() {
    return sessionStorage.getItem('token') || localStorage.getItem('authToken') || localStorage.getItem('token') || '';
}

function getUserRole() {
    return (sessionStorage.getItem('userRole') || localStorage.getItem('userRole') || '').toUpperCase();
}

//validar matrícula
function isValidPlate(plate) {
    const cleanPlate = plate.trim().toUpperCase();
    const plateRegex = /^\d{4}\s?[A-Z]{3}$/;
    return plateRegex.test(cleanPlate);
}

//update a la navegación
function updateAuthNavigation() {
    const navMenu = document.getElementById('navMenu');
    if (!navMenu) return;

    const token = getAuthToken();
    const role = (getUserRole() || '').toUpperCase();
    const loginLink = navMenu.querySelector('a[href="login.html"]');
    let profileLink = navMenu.querySelector('a[href="perfil.html"]');
    let adminLink = navMenu.querySelector('a[href="panel_admin.html"]');
    let logoutLink = navMenu.querySelector('#navLogoutLink');

    if (token) {
        if (!profileLink) {
            profileLink = document.createElement('a');
            profileLink.href = 'perfil.html';
            profileLink.textContent = 'Perfil';

            if (loginLink) {
                loginLink.replaceWith(profileLink);
            } else {
                navMenu.appendChild(profileLink);
            }
        }

        if (role.includes('ADMIN') && !adminLink) {
            adminLink = document.createElement('a');
            adminLink.href = 'panel_admin.html';
            adminLink.textContent = 'Panel Admin';
            profileLink.insertAdjacentElement('afterend', adminLink);
        } else if (!role.includes('ADMIN') && adminLink) {
            adminLink.remove();
        }

        if (!logoutLink) {
            logoutLink = document.createElement('a');
            logoutLink.href = '#';
            logoutLink.id = 'navLogoutLink';
            logoutLink.textContent = 'Cerrar sesión';
            logoutLink.addEventListener('click', (event) => {
                event.preventDefault();
                logout();
            });
        navMenu.appendChild(logoutLink);

        } else {
            if (logoutLink) {
                logoutLink.remove();
            }

            if (adminLink) {
                adminLink.remove();
            }

            if (profileLink) {
                const newLoginLink = document.createElement('a');
                newLoginLink.href = 'login.html';
                newLoginLink.textContent = 'Inicio de sesión';
                profileLink.replaceWith(newLoginLink);
            }
        }
    }
}

// --- Lógica específica de index.html ---
function initIndexPage() {
    checkSupportNotice();
    checkPendingVehicleNotice()
    const main = document.querySelector('main');
    const busquedaForm = document.getElementById('busquedaForm');
    const plateInput = document.getElementById('plateInput');
    const statusMessage = document.getElementById('statusMessage');

    const token = getAuthToken();
    const role = getUserRole();

    if (token && (role.includes('INDIVIDUAL') || role.includes('ADMIN')) && main && !document.getElementById('addVehiclePrompt')) {
        const promptBox = document.createElement('div');
        promptBox.id = 'addVehiclePrompt';
        promptBox.className = 'add-vehicle-prompt';
        promptBox.innerHTML = `
            <span>¿Quieres añadir tu vehículo?</span>
            <a href="registro_vehiculo.html" class="btn btn-green">Añadir</a>
        `;
        main.appendChild(promptBox);
    }
    
    // 2. Envío del formulario de búsqueda de matrícula
    if (busquedaForm && plateInput) {
        busquedaForm.addEventListener('submit', async (e) => {
            e.preventDefault();
            const plate = plateInput.value.trim().toUpperCase();
            if (!plate) {
                if (statusMessage) {
                    statusMessage.textContent = 'Introduce una matrícula.';
                    plateInput.focus();
                    return;
                }
            }
            if (!isValidPlate(plate)) {
                if (statusMessage) {
                    statusMessage.textContent = 'Introduce una matrícula válida de 4 números y 3 letras (ej: 1234ABC).';
                }
                return;
            }

            if (statusMessage) {
                statusMessage.textContent = 'Buscando vehículo...';
            }

            try {
                const response = await fetch(`${API_BASE_URL}/public/vehicles/plate/${encodeURIComponent(plate)}`);

                if (response.status === 404) {
                    if (statusMessage) statusMessage.textContent = 'Vehículo no encontrado';
                } else if (response.ok) {
                    window.location.href = `ficha.html?plate=${encodeURIComponent(plate)}`;
                } else if (statusMessage) {
                    statusMessage.textContent = `Error en el servidor (Código: ${response.status})`;
                }
            } catch (error) {
                console.error('Error de red:', error);
                if (statusMessage) {
                    statusMessage.textContent = 'Error de conexión con el servidor backend.';
                }
            }
        });
    }
}

function getVehicleVinFromDto(dto) {
    return (dto?.vin || dto?.vinNumber || dto?.bastidor || '').trim().toUpperCase();
}

async function loadVehicleSummary(plate) {
    const res = await fetch(`${API_BASE_URL}/public/vehicles/plate/${encodeURIComponent(plate)}`);
    if (!res.ok) throw new Error(`HTTP ${res.status}`);
    const dto = await res.json();

    const finalPlate = (dto.licensePlate || plate).trim().toUpperCase();
    const vin = getVehicleVinFromDto(dto);

    sessionStorage.setItem('selectedPlate', finalPlate);
    if (vin) {
        sessionStorage.setItem('selectedVin', vin);
    }

    const resPlate = document.getElementById('res-plate');
    const brandEl = document.getElementById('res-brand');
    const modelEl = document.getElementById('res-model');
    const kmEl = document.getElementById('res-km');
    const yearEl = document.getElementById('res-year');

    if (resPlate) resPlate.textContent = finalPlate;
    if (brandEl) brandEl.textContent = dto.brand || '---';
    if (modelEl) modelEl.textContent = dto.model || '---';
    if (kmEl) {
        kmEl.textContent = (dto.currentMileage !== null && dto.currentMileage !== undefined)
            ? `${dto.currentMileage} km`
            : '---';
    }
    if (yearEl) yearEl.textContent = dto.manufacturingYear || '---';

    return { dto, finalPlate, vin };
}

function buildMaintenanceUrl(plate, vin) {
    const query = new URLSearchParams();
    if (plate) query.set('plate', plate);
    if (vin) query.set('vin', vin);
    const qs = query.toString();
    return qs ? `registro_mantenimiento.html?${qs}` : 'registro_mantenimiento.html';
}

function initFichaPage() {
    const resPlate = document.getElementById('res-plate');
    if (!resPlate) return;

    const statusMessage = document.getElementById('statusMessage');
    const urlParams = new URLSearchParams(window.location.search);
    const plate = (urlParams.get('plate') || sessionStorage.getItem('selectedPlate') || '').trim().toUpperCase();

    if (!plate) {
        if (statusMessage) statusMessage.textContent = 'No se ha indicado ninguna matrícula.';
        return;
    }

    const linkaHistorial = document.getElementById('linkaHistorial');
    if (linkaHistorial) {
        linkaHistorial.href = `historial.html?plate=${encodeURIComponent(plate)}`;
    }

    if (statusMessage) statusMessage.textContent = 'Cargando ficha...';

    loadVehicleSummary(plate)
        .then(({ finalPlate }) => {
            if (linkaHistorial) {
                linkaHistorial.href = `historial.html?plate=${encodeURIComponent(finalPlate)}`;
            }
            if (statusMessage) statusMessage.textContent = '';
        })
        .catch(err => {
            console.error('Error al cargar la ficha:', err);
            if (statusMessage) {
                statusMessage.textContent = 'No se pudo cargar la información del vehículo.';
            }
        });
}

function initHistorialPage() {
    checkPendingMaintenanceNotice()
    initPdfDownload()
    const historyList = document.getElementById('historyList');
    if (!historyList) return;

    const urlParams = new URLSearchParams(window.location.search);
    const plate = (urlParams.get('plate') || sessionStorage.getItem('selectedPlate') || '').trim().toUpperCase();
    let vin = (urlParams.get('vin') || sessionStorage.getItem('selectedVin') || '').trim().toUpperCase();

    const token = getAuthToken();
    const role = getUserRole();
    const addContainer = document.getElementById('addMaintenanceContainer');
    let addBtn = document.getElementById('addMaintenanceBtn');

if (token && (role.includes('TECHNICIAN') || role.includes('ADMIN')) && addContainer && !addBtn) {
        addBtn = document.createElement('a');
        addBtn.id = 'addMaintenanceBtn';
        addBtn.className = 'btn btn-green';
        addBtn.textContent = 'Añadir mantenimiento';
        addBtn.href = buildMaintenanceUrl(plate, vin);
        addContainer.appendChild(addBtn);
    }

    if (!plate) {
        historyList.innerHTML = '<p>No se ha indicado ninguna matrícula.</p>';
        return;
    }

    loadVehicleSummary(plate)
        .then(({ vin: fetchedVin }) => {
            if (fetchedVin) {
                vin = fetchedVin;
                if (addBtn) {
                    addBtn.href = buildMaintenanceUrl(plate, vin);
                }
            }
        })
        .catch(() => {
            // Si falla la ficha, el historial puede seguir intentando cargarse
        });

    historyList.innerHTML = '<p>Cargando historial...</p>';

    fetch(`${API_BASE_URL}/public/vehicles/plate/${encodeURIComponent(plate)}/history`)
        .then(res => {
            if (!res.ok) throw new Error(`HTTP ${res.status}`);
            return res.json();
        })
        .then(data => {
            const repairs = Array.isArray(data?.repairs)
                ? data.repairs.map(item => ({ ...item, _category: 'Reparación' }))
                : [];
            const itv = Array.isArray(data?.itv)
                ? data.itv.map(item => ({ ...item, _category: 'ITV' }))
                : [];
            const fines = Array.isArray(data?.fines)
                ? data.fines.map(item => ({ ...item, _category: 'Multa' }))
                : [];
            const others = Array.isArray(data?.others)
                ? data.others.map(item => ({ ...item, _category: 'Registro' }))
                : [];

            const items = [...repairs, ...itv, ...fines, ...others];

            if (items.length === 0) {
                historyList.innerHTML = '<p>No hay registros de historial para este vehículo.</p>';
                return;
            }

            historyList.innerHTML = items.map(item => {
                const title = item.repairType || item.fineNumber || item.result || item.description || item._category || 'Registro';
                const subtitle = item.workshop || item.result || '';
                const dateVal = item.repairDate || item.inspectionDate || item.fineDate || item.date || '';
                const descVal = item.reason || item.description || '';

                return `
                    <div class="list-item">
                        <p class="history-title">${title} (${item._category})</p>
                        <p class="history-details">${subtitle} <span>${dateVal}</span></p>
                        <p class="history-description">${descVal}</p>
                    </div>
                `;
            }).join('');
        })
        .catch(err => {
            console.error('Error al cargar el historial:', err);
            historyList.innerHTML = '<p>No se pudo cargar el historial de mantenimiento.</p>';
        });
}

function initPdfDownload() {
    const pdfBtn = document.getElementById('pdf-btn');
    if (!pdfBtn || pdfBtn.dataset.bound === 'true') return;
    pdfBtn.dataset.bound = 'true';

    pdfBtn.addEventListener('click', () => {
        if (!window.jspdf || !window.jspdf.jsPDF) {
            alert('No se pudo cargar la librería para generar el PDF.');
            return;
        }

        const { jsPDF } = window.jspdf;
        const doc = new jsPDF();

        const getText = (id) => (document.getElementById(id)?.textContent || '---').trim();
        const plate = getText('res-plate');
        const brand = getText('res-brand');
        const model = getText('res-model');
        const km = getText('res-km');
        const year = getText('res-year');

        let y = 20;
        const marginX = 16;
        const maxWidth = 178;

        const ensureSpace = (needed = 10) => {
            if (y + needed > 280) {
                doc.addPage();
                y = 20;
            }
        };

        // Cabecera y ficha técnica
        doc.setFont('helvetica', 'bold');
        doc.setFontSize(18);
        doc.text('AutentIFPcar - Resumen del Vehículo', marginX, y);
        y += 10;

        doc.setFontSize(13);
        doc.text('Ficha Técnica', marginX, y);
        y += 7;

        doc.setFont('helvetica', 'normal');
        doc.setFontSize(11);
        [
            `Matrícula: ${plate}`,
            `Marca: ${brand}`,
            `Modelo: ${model}`,
            `Km actual: ${km}`,
            `Año creado: ${year}`
        ].forEach((line) => {
            doc.text(line, marginX, y);
            y += 6;
        });

        y += 6;
        ensureSpace(12);

        // Historial de mantenimiento
        doc.setFont('helvetica', 'bold');
        doc.setFontSize(13);
        doc.text('Historial de mantenimiento', marginX, y);
        y += 8;

        const items = document.querySelectorAll('#historyList .list-item');
        if (items.length === 0) {
            doc.setFont('helvetica', 'italic');
            doc.setFontSize(11);
            doc.text('No hay registros de mantenimiento para mostrar.', marginX, y);
        } else {
            items.forEach((item, idx) => {
                const title = (item.querySelector('.history-title')?.textContent || 'Registro').trim();
                const details = (item.querySelector('.history-details')?.textContent || '').replace(/\s+/g, ' ').trim();
                const desc = (item.querySelector('.history-description')?.textContent || '').trim();

                ensureSpace(24);
                doc.setFont('helvetica', 'bold');
                doc.setFontSize(11);
                doc.text(`${idx + 1}. ${title}`, marginX, y);
                y += 5;

                if (details) {
                    doc.setFont('helvetica', 'italic');
                    doc.setFontSize(10);
                    doc.text(details, marginX + 3, y);
                    y += 5;
                }

                if (desc) {
                    doc.setFont('helvetica', 'normal');
                    doc.setFontSize(10);
                    const wrappedDesc = doc.splitTextToSize(desc, maxWidth - 3);
                    ensureSpace(wrappedDesc.length * 5 + 4);
                    doc.text(wrappedDesc, marginX + 3, y);
                    y += wrappedDesc.length * 5;
                }

                y += 5;
            });
        }

        // Limpiamos caracteres no válidos para nombres de archivo y formateamos
        const cleanStr = (str) => str && str !== '---' ? str.toLowerCase().replace(/[^a-z0-9_-]/gi, '-') : 'desconocido';
        const cleanBrand = cleanStr(brand);
        const cleanModel = cleanStr(model);
        const cleanPlate = cleanStr(plate);

        doc.save(`historial-${cleanBrand}-${cleanModel}-${cleanPlate}.pdf`);
    });
}

function initSupportPage() {
    const form = document.getElementById('supportForm');
    if (!form || form.dataset.bound === 'true') return;
    form.dataset.bound = 'true';

    const emailInput = document.getElementById('correo');
    const statusEl = document.getElementById('statusMessage');

    form.addEventListener('submit', (event) => {
        event.preventDefault();

        if (!emailInput || !emailInput.checkValidity()) {
            if (statusEl) {
                statusEl.textContent = 'Introduce un correo electrónico válido.';
                statusEl.classList.add('error');
            }
            return;
        }

        sessionStorage.setItem('supportSubmitted', 'true');
        window.location.href = 'index.html';
    });
}

function checkSupportNotice() {
    if (sessionStorage.getItem('supportSubmitted') !== 'true') return;

    sessionStorage.removeItem('supportSubmitted');
    alert('Comprueba tu bandeja de entrada, el equipo de soporte se ha puesto en contacto contigo.');
}

function initMaintenancePage() {
    const form = document.getElementById('mantenimientoForm');
    if (!form || form.dataset.bound === 'true') return;
    form.dataset.bound = 'true';

    const statusEl = document.getElementById('statusMessage');
    const setStatus = (msg, isError = false) => {
        if (!statusEl) return;
        statusEl.textContent = msg;
        statusEl.classList.toggle('error', isError);
    };

    const params = new URLSearchParams(window.location.search);
    const plate = (params.get('plate') || sessionStorage.getItem('selectedPlate') || '').trim().toUpperCase();
    const vin = (params.get('vin') || sessionStorage.getItem('selectedVin') || '').trim().toUpperCase();

    if (!vin) {
        setStatus('No se ha recibido el bastidor (VIN) del vehículo para registrar el mantenimiento.', true);
    }

    form.addEventListener('submit', async (event) => {
        event.preventDefault();
        setStatus('');

        if (!vin) {
            setStatus('Falta el bastidor (VIN) del vehículo. Vuelve atrás e inténtalo de nuevo.', true);
            return;
        }

        const tipo = document.getElementById('tipoMantenimiento')?.value.trim() || '';
        const taller = document.getElementById('nombreTaller')?.value.trim() || '';
        const fechaHora = document.getElementById('fechaHora')?.value || '';
        const descripcion = document.getElementById('descripcionMantenimiento')?.value.trim() || '';
        const fileInput = document.getElementById('facturaArchivo');
        const file = fileInput?.files?.[0] || null;

        if (!tipo || !taller || !fechaHora || !descripcion) {
            setStatus('Completa todos los campos obligatorios antes de registrar.', true);
            return;
        }

        const token = getAuthToken();
        const repairDate = fechaHora.includes('T') ? fechaHora.split('T')[0] : fechaHora;

        const payload = {
            repairType: tipo,
            completed: true,
            reason: descripcion,
            repairDate,
            workshop: taller
        };

        try {
            setStatus('Enviando registro de mantenimiento...', false);

            

            const response = await fetch(`${API_BASE_URL}/vehicles/${encodeURIComponent(vin)}/repairs`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    ...(token ? { Authorization: `Bearer ${token}` } : {})
                },
                body: JSON.stringify(payload)
            });

            if (!response.ok) {
                throw new Error(`Error HTTP ${response.status}`);
            }

            const createdRecord = await response.json().catch(() => ({}));

            if (file && createdRecord.id != null) {
                const docFormData = new FormData();
                docFormData.append('file', file);
                docFormData.append('repairId', String(createdRecord.id));

                const docResponse = await fetch(`${API_BASE_URL}/documents`, {
                    method: 'POST',
                    headers: token ? { Authorization: `Bearer ${token}` } : {},
                    body: docFormData
                });

                if (!docResponse.ok) {
                    throw new Error(`Error HTTP ${docResponse.status} al subir la factura`);
                }
            }

            sessionStorage.setItem(
                'pendingMaintenanceNotice',
                'Registro enviado correctamente; falta la validación de los administradores para que sea visible.'
            );
            window.location.href = plate
                ? `historial.html?plate=${encodeURIComponent(plate)}`
                : 'index.html';
        } catch (error) {
            setStatus('No se pudo enviar el registro de mantenimiento. Inténtalo de nuevo.', true);
        }
    });
}

function checkPendingMaintenanceNotice() {
    const notice = sessionStorage.getItem('pendingMaintenanceNotice');
    if (!notice) return;

    sessionStorage.removeItem('pendingMaintenanceNotice');
    alert(notice);
}

function initRegisterVehiclePage() {
    const form = document.getElementById('registroVehiculoForm');
    if (!form || form.dataset.bound === 'true') return;
    form.dataset.bound = 'true';

    const statusEl = document.getElementById('statusMessage');
    const setStatus = (msg, isError = false) => {
        if (!statusEl) return;
        statusEl.textContent = msg;
        statusEl.classList.toggle('error', isError);
    };

    const vinRegex = /^[A-HJ-NPR-Z0-9]{17}$/;
    const plateRegex = /^[A-Za-z0-9-]{4,15}$/;

    form.addEventListener('submit', async (event) => {
        event.preventDefault();
        setStatus('');

        const vin = document.getElementById('bastidor')?.value.trim().toUpperCase() || '';
        const licensePlate = document.getElementById('matricula')?.value.trim().toUpperCase() || '';
        const brand = document.getElementById('marca')?.value.trim() || '';
        const model = document.getElementById('modelo')?.value.trim() || '';
        const mileageRaw = document.getElementById('kilometraje')?.value ?? '';
        const yearRaw = document.getElementById('anioCreacion')?.value ?? '';

        const currentMileage = mileageRaw.trim() === '' ? NaN : Number(mileageRaw);
        const manufacturingYear = yearRaw.trim() === '' ? NaN : Number(yearRaw);

        if (!vin || !licensePlate || !brand || !model || Number.isNaN(currentMileage) || Number.isNaN(manufacturingYear)) {
            setStatus('Completa todos los campos obligatorios con valores válidos.', true);
            return;
        }

        if (!vinRegex.test(vin)) {
            setStatus('El VIN debe tener 17 caracteres alfanuméricos sin I, O ni Q.', true);
            return;
        }

        if (!plateRegex.test(licensePlate)) {
            setStatus('La matrícula debe tener entre 4 y 15 caracteres alfanuméricos o guion.', true);
            return;
        }

        if (brand.length > 50 || model.length > 50) {
            setStatus('La marca y el modelo no pueden superar los 50 caracteres.', true);
            return;
        }

        if (!Number.isInteger(manufacturingYear) || manufacturingYear < 1901 || manufacturingYear > 2100) {
            setStatus('El año de fabricación debe estar entre 1901 y 2100.', true);
            return;
        }

        if (!Number.isInteger(currentMileage) || currentMileage < 0) {
            setStatus('El kilometraje debe ser un número entero mayor o igual a 0.', true);
            return;
        }

        const payload = {
            vin,
            licensePlate,
            brand,
            model,
            manufacturingYear,
            currentMileage
        };

        try {
            setStatus('Registrando vehículo...', false);

            const token = getAuthToken();
            const response = await fetch(`${API_BASE_URL}/vehicles`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    ...(token ? { Authorization: `Bearer ${token}` } : {})
                },
                body: JSON.stringify(payload)
            });

            if (!response.ok) {
                let errorMsg = `Error HTTP ${response.status}`;
                try {
                    const errData = await response.json();
                    errorMsg = errData.message || errData.error || errorMsg;
                } catch (_) {
                    const errText = await response.text().catch(() => '');
                    if (errText) errorMsg = errText;
                }
                throw new Error(errorMsg);
            }

            sessionStorage.setItem(
                'pendingVehicleNotice',
                'Vehículo registrado correctamente; falta la confirmación para que quede validado.'
            );
            window.location.href = 'index.html';
        } catch (error) {
            setStatus('No se pudo registrar el vehículo. Revisa los datos e inténtalo de nuevo.', true);
        }
    });
}

function checkPendingVehicleNotice() {
    const notice = sessionStorage.getItem('pendingVehicleNotice');
    if (!notice) return;

    sessionStorage.removeItem('pendingVehicleNotice');
    alert(notice);
}
//BORRAR ESTA FUNCIÓN EN CUANTO TENGAMOS EL ENDPOINT DE LISTAR VEHÍCULOS HECHO//
async function getSimulatedApprovedUserVehicles(me) {
    // Simulación temporal hasta crear el endpoint en backend (ej. GET /vehicles/mine?status=APPROVED)
    // Si devuelves [] o cambias el array de prueba, verás ambos comportamientos.
    const currentUserId = me?.id ?? me?.userId ?? null;
    if (!currentUserId) return [];

    const mockVehicles = [
        {
            vin: 'VF1RFD00012345678',
            licensePlate: '1234ABC',
            brand: 'Renault',
            model: 'Clio',
            manufacturingYear: 2021,
            currentMileage: 48500,
            createdBy: currentUserId,
            reviewStatus: 'APPROVED'
        }
    ];

    return mockVehicles.filter(
        (v) => v.createdBy === currentUserId && v.reviewStatus === 'APPROVED'
    );
}
function renderApprovedVehiclesList(vehiclesListEl, vehicles) {
    if (!vehiclesListEl) return;

    const approvedVehicles = Array.isArray(vehicles)
        ? vehicles.filter((v) => !v.reviewStatus || v.reviewStatus === 'APPROVED')
        : [];

    if (approvedVehicles.length === 0) {
        vehiclesListEl.innerHTML = '<li>No tiene vehículos registrados</li>';
        return;
    }

    vehiclesListEl.innerHTML = approvedVehicles.map((v) => {
        const plate = (v.licensePlate || '').trim().toUpperCase();
        const vin = (v.vin || '').trim().toUpperCase();
        const title = [v.brand, v.model].filter(Boolean).join(' ') || plate || vin || 'Vehículo';
        const kmText = (v.currentMileage !== null && v.currentMileage !== undefined)
            ? `${v.currentMileage} km`
            : null;

        const details = [
            plate ? `Matrícula: ${plate}` : null,
            v.manufacturingYear ? `Año: ${v.manufacturingYear}` : null,
            kmText ? `Km: ${kmText}` : null
        ].filter(Boolean).join(' · ');

        const fichaLink = plate
            ? `<div><a href="ficha.html?plate=${encodeURIComponent(plate)}">Ver ficha</a></div>`
            : '';

        return `
            <li class="list-item">
                <strong>${title}</strong>
                ${details ? `<div><small>${details}</small></div>` : ''}
                ${fichaLink}
            </li>
        `;
    }).join('');
}

async function initProfilePage() {
    const usernameEl = document.getElementById('perfilnomUsuario');
    const emailEl = document.getElementById('perfilEmail');
    const roleEl = document.getElementById('perfilRol');
    const vehiclesListEl = document.getElementById('listaVehiculos');
    const logoutBtn = document.getElementById('btnLogout');
    const statusEl = document.getElementById('statusMessage');

    if (!usernameEl && !emailEl && !logoutBtn) return;

    if (vehiclesListEl) {
        vehiclesListEl.innerHTML = '<li>No tiene vehículos registrados</li>';
    }

    if (logoutBtn && logoutBtn.dataset.bound !== 'true') {
        logoutBtn.dataset.bound = 'true';
        logoutBtn.addEventListener('click', logout);
    }

    const token = typeof getAuthToken === 'function'
            ? getAuthToken()
            : (sessionStorage.getItem('token') || localStorage.getItem('token') || '');

    let username = sessionStorage.getItem('username') || localStorage.getItem('username') || '';
    let email = sessionStorage.getItem('userEmail') || localStorage.getItem('userEmail') || '';

    if (usernameEl) usernameEl.textContent = username || '---';
    if (emailEl) emailEl.textContent = email || '---';

    if (!token) {
        if (statusEl) statusEl.textContent = 'No has iniciado sesión.';
        return;
    }

    try {
        const response = await fetch(`${API_BASE_URL}/auth/me`, {
            method: 'GET',
            headers: {
                Authorization: `Bearer ${token}`
            }
        });

        if (!response.ok) {
            throw new Error(`Error HTTP ${response.status}`);
        }

        const me = await response.json();

        username = me.username || username;
        email = me.email || email;
        if (me.username) sessionStorage.setItem('username', me.username);
        if (me.email) sessionStorage.setItem('userEmail', me.email);

        const cleanRole = me.role ? String(me.role).toUpperCase().replace(/^ROLE_/, '') : '';
        if (cleanRole) {
            sessionStorage.setItem('userRole', cleanRole);
            if (roleEl) roleEl.textContent = cleanRole;
        }

        if (usernameEl) usernameEl.textContent = username || '---';
        if (emailEl) emailEl.textContent = email || '---';

        //CUANDO TENGAMOS EL ENDPOINT SE BORRA ESTA FUNCION Y SE DESCOMENTA LA DE DEBAJO//
        if (vehiclesListEl) {
            const approvedVehicles = await getSimulatedApprovedUserVehicles(me);
            renderApprovedVehiclesList(vehiclesListEl, approvedVehicles);
        }
        /*CUANDO TENGAMOS EL ENDOPOINT SE DESCOMENTA
        if (vehiclesListEl) {
            const vehiclesResponse = await fetch(`${API_BASE_URL}/vehicles/mine`, {
                method: 'GET',
                headers: {
                    Authorization: `Bearer ${token}`
                }
            });

            if (!vehiclesResponse.ok) {
                throw new Error(`Error HTTP ${vehiclesResponse.status}`);
            }

            const approvedVehicles = await vehiclesResponse.json();
            renderApprovedVehiclesList(vehiclesListEl, approvedVehicles);
        }*/
    } catch (error) {
        console.error('Error al cargar el perfil:', error);
        if (statusEl) {
            statusEl.textContent = 'No se pudieron actualizar los datos del perfil desde el servidor.';
        }
        if (vehiclesListEl) {
            vehiclesListEl.innerHTML = '<li>No tiene vehículos registrados</li>';
        }
    }
}

function logout() {
    [
        'token',
        'userRole',
        'username',
        'userEmail',
        'loginIdentifier',
        'userId',
        'fullName',
        'validated'
    ].forEach((key) => {
        sessionStorage.removeItem(key);
        localStorage.removeItem(key);
    });

    window.location.href = 'login.html';
}

function saveUserSession(data, fallbackIdentifier = '') {
    const user = data.user || data.usuario || data;
    const cleanFallback = (fallbackIdentifier || '').trim();
    const isEmailInput = cleanFallback.includes('@');

    const token = data.token || data.accessToken || user.token || '';
    const role = (
        data.role ||
        data.rol ||
        user.role ||
        user.rol ||
        (Array.isArray(data.roles) ? data.roles[0] : '') ||
        ''
    ).toString().toUpperCase().replace(/^ROLE_/, '');

    const username =
        user.username ||
        user.nombreUsuario ||
        data.username ||
        data.nombreUsuario ||
        (!isEmailInput ? cleanFallback : '');

    const email =
        user.email ||
        user.correo ||
        data.email ||
        data.correo ||
        (isEmailInput ? cleanFallback : '');

    const loginIdentifier = data.loginIdentifier || user.loginIdentifier || cleanFallback;
    const userId = user.id ?? data.id ?? '';
    const fullName = user.nombreCompleto || user.fullName || user.nombre || data.nombre || '';
    const validated = user.validated ?? user.validado ?? user.enabled ?? data.validated ?? '';

    sessionStorage.setItem('token', token);
    sessionStorage.setItem('userRole', role);
    sessionStorage.setItem('username', username);
    sessionStorage.setItem('userEmail', email);
    sessionStorage.setItem('loginIdentifier', loginIdentifier);
    sessionStorage.setItem('userId', String(userId));
    sessionStorage.setItem('fullName', fullName);
    sessionStorage.setItem('validated', String(validated));
}

function initLoginPage() {
    const form = document.getElementById('loginForm');
    if (!form || form.dataset.bound === 'true') return;
    form.dataset.bound = 'true';

    const statusEl = document.getElementById('statusMessage');

    form.addEventListener('submit', async (event) => {
        event.preventDefault();

        const identifier = document.getElementById('loginUser')?.value.trim() || '';
        const password = document.getElementById('loginPassword')?.value || '';

        if (!identifier || !password) {
            if (statusEl) statusEl.textContent = 'Introduce tu usuario o correo y tu contraseña.';
            return;
        }

        if (statusEl) statusEl.textContent = 'Iniciando sesión...';

        try {
            const payload = {
                username: identifier,
                password
            };

            const response = await fetch(`${API_BASE_URL}/auth/login`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(payload)
            });

            if (!response.ok) {
                let errorMsg = 'Usuario/correo o contraseña incorrectos.';
                try {
                    const errData = await response.json();
                    errorMsg = errData.message || errData.error || errorMsg;
                } catch (_) {
                    const errText = await response.text();
                    if (errText) errorMsg = errText;
                }
                throw new Error(errorMsg);
            }

            const data = await response.json();
            saveUserSession(data, identifier);

            window.location.href = 'index.html';
        } catch (error) {
            if (statusEl) {
                statusEl.textContent = error.message || 'No se pudo iniciar sesión.';
            }
        }
    });
}

function initRegisterPage() {
    const registroForm = document.getElementById('registroForm');
    if (!registroForm || registroForm.dataset.bound === 'true') return;
    registroForm.dataset.bound = 'true';

    const statusMessage = document.getElementById('statusMessage');

    registroForm.addEventListener('submit', async (e) => {
        e.preventDefault();

        const usernameInput = document.getElementById('registroUsername');
        const emailInput = document.getElementById('registroEmail');
        const passwordInput = document.getElementById('registroPassword');

        const username = usernameInput?.value.trim() || '';
        const email = emailInput?.value.trim() || '';
        const password = passwordInput?.value || '';

        if (username.length < 3 || username.length > 50) {
            if (statusMessage) {
                statusMessage.textContent = 'El nombre de usuario debe tener entre 3 y 50 caracteres.';
            }
            usernameInput?.focus();
            return;
        }

        const emailOk = typeof isValidEmail === 'function'
            ? isValidEmail(email)
            : /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email);

        if (!emailOk || email.length > 150) {
            if (statusMessage) {
                statusMessage.textContent = 'Introduce un correo electrónico válido (máximo 150 caracteres).';
            }
            emailInput?.focus();
            return;
        }

        if (password.length < 8 || password.length > 72) {
            if (statusMessage) {
                statusMessage.textContent = 'La contraseña debe tener entre 8 y 72 caracteres.';
            }
            passwordInput?.focus();
            return;
        }

        if (statusMessage) {
            statusMessage.textContent = 'Registrando usuario...';
        }

        const payload = { username, email, password };

        try {
            const response = await fetch(`${API_BASE_URL}/auth/register`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(payload)
            });

            const data = await response.json().catch(() => ({}));

            if (!response.ok) {
                if (statusMessage) {
                    statusMessage.textContent = data.message || `Error en el registro (Código: ${response.status})`;
                }
                return;
            }

            const hasToken = Boolean(data.token || data.accessToken || data.user?.token);

            if (hasToken && typeof saveUserSession === 'function') {
                saveUserSession(data, username || email);
            } else {
                const loginResponse = await fetch(`${API_BASE_URL}/auth/login`, {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({
                        login: username,
                        usernameOrEmail: username,
                        username,
                        email,
                        password
                    })
                });

                const loginData = await loginResponse.json().catch(() => ({}));

                if (!loginResponse.ok) {
                    if (statusMessage) {
                        statusMessage.textContent = loginData.message || 'Cuenta creada, pero no se pudo iniciar sesión automáticamente.';
                    }
                    return;
                }

                if (typeof saveUserSession === 'function') {
                    saveUserSession(loginData, username || email);
                }
            }

            if (statusMessage) {
                statusMessage.textContent = data.message || 'Cuenta creada correctamente.';
            }

            const redirectUrl = registroForm.getAttribute('action') || 'index.html';
            window.location.href = redirectUrl;
        } catch (error) {
            console.error('Error de red en registro:', error);
            if (statusMessage) {
                statusMessage.textContent = 'Error de conexión con el servidor backend.';
            }
        }
    });
}

function initAdminPage() {
    const adminContent = document.getElementById('adminContent');
    const adminTabBody = document.getElementById('adminTabBody') || adminContent;
    const statusMessage = document.getElementById('statusMessage');
    const tabs = document.querySelectorAll('.admin-tab[data-tab]');

    if (!adminContent || tabs.length === 0) return;

    const token = typeof getAuthToken === 'function'
        ? getAuthToken()
        : (sessionStorage.getItem('token') || localStorage.getItem('token') || '');

    const role = (
        sessionStorage.getItem('userRole') ||
        localStorage.getItem('userRole') ||
        ''
    ).toString().toUpperCase().replace(/^ROLE_/, '');

    // Protección de acceso: solo usuarios con sesión y rol ADMIN
    if (!token || role !== 'ADMIN') {
        window.location.replace('index.html');
        return;
    }

    if (adminContent.dataset.bound === 'true') return;
    adminContent.dataset.bound = 'true';

    const authHeaders = {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${token}`
    };

    function setActiveTab(activeTabName) {
        tabs.forEach((tab) => {
            const isSelected = tab.dataset.tab === activeTabName;
            tab.classList.toggle('is-active', isSelected);
            tab.setAttribute('aria-selected', String(isSelected));
        });
    }

    async function loadUsuariosTab() {
        adminTabBody.innerHTML = `
            <h2 class="card-title">Gestión de usuarios</h2>
            <p>Cargando usuarios...</p>
        `;

        try {
            const response = await fetch(`${API_BASE_URL}/admin/technicians`, {
                headers: authHeaders
            });

            if (!response.ok) {
                throw new Error(`Error al cargar usuarios (${response.status})`);
            }

            const tecnicos = await response.json();

            const pendientesTecnicos = Array.isArray(tecnicos)
                ? tecnicos.filter((t) => (t.accountStatus || '').toString().toUpperCase() === 'PENDING')
                : [];

            const rowsHtml = pendientesTecnicos.length > 0
                ? pendientesTecnicos.map((t) => {
                    const id = t.userId ?? t.id ?? '';
                    const username = t.username || 'tecnico';
                    const workshop = t.workshopName ? ` · ${t.workshopName}` : '';
                    const status = (t.accountStatus || '').toString().toUpperCase();

                    return `
                        <div class="admin-row" data-technician-id="${id}">
                            <span><strong>@${username}</strong>${workshop}${status ? ` — ${status}` : ''}</span>
                            <div>
                                <button type="button" class="btn-decision" data-id="${id}" data-decision="APPROVED" title="Aprobar técnico">✓</button>
                                <button type="button" class="btn-decision" data-id="${id}" data-decision="REJECTED" title="Rechazar técnico">✗</button>
                            </div>
                        </div>
                    `;
                }).join('')
                : '<p>No quedan usuarios pendientes por validar.</p>';

            adminTabBody.innerHTML = `
                <h2 class="card-title">Gestión de usuarios</h2>
                <div class="list-item">${rowsHtml}</div>
            `;
        } catch (error) {
            adminTabBody.innerHTML = `
                <h2 class="card-title">Gestión de usuarios</h2>
                <p>No se pudieron cargar los usuarios.</p>
            `;
            if (statusMessage) statusMessage.textContent = error.message;
        }
    }

    async function loadCambiosTab() {
        adminTabBody.innerHTML = `
            <h2 class="card-title"><u>Validar cambios</u></h2>
            <p>Cargando elementos pendientes de validación...</p>
        `;

        try {
            const [recordsRes, vehiclesRes] = await Promise.all([
                fetch(`${API_BASE_URL}/admin/records?status=PENDING`, { headers: authHeaders }),
                fetch(`${API_BASE_URL}/admin/vehicles?status=PENDING`, { headers: authHeaders })
            ]);

            if (!recordsRes.ok || !vehiclesRes.ok) {
                throw new Error(`Error al cargar pendientes (registros: ${recordsRes.status}, vehículos: ${vehiclesRes.status})`);
            }

            const [records, vehicles] = await Promise.all([
                recordsRes.json(),
                vehiclesRes.json()
            ]);

            const pendientes = [];

            if (Array.isArray(vehicles)) {
                vehicles.forEach((v) => {
                    const vin = v.vin || '';
                    const plate = v.licensePlate || vin;
                    const autor = v.createdBy || 'sin autor';
                    const marcaModelo = [v.brand, v.model].filter(Boolean).join(' ');
                    pendientes.push({
                        kind: 'vehicle',
                        id: vin,
                        autor,
                        detalle: `Vehículo ${plate}${marcaModelo ? ` (${marcaModelo})` : ''}`,
                        tipoLabel: 'VEHICLE'
                    });
                });
            }

            if (Array.isArray(records)) {
                records.forEach((r) => {
                    const rawType = (r.type || 'record').toString().toLowerCase();
                    const id = r.id ?? '';
                    const autor = r.submittedBy || 'usuario';
                    const detalle = r.data?.description || r.data?.repairType || r.data?.fineNumber || r.vin || `Registro #${id}`;
                    pendientes.push({
                        kind: 'record',
                        type: rawType,
                        id,
                        autor,
                        detalle,
                        tipoLabel: rawType.toUpperCase()
                    });
                });
            }

            const rowsHtml = pendientes.length > 0
                ? pendientes.map((item) => `
                    <div class="admin-row" data-kind="${item.kind}" data-type="${item.type || ''}" data-id="${item.id}">
                        <span><strong>@${item.autor}:</strong> ${item.detalle}</span>
                        <div>
                            <button type="button" class="btn-decision btn-approve" data-kind="${item.kind}" data-type="${item.type || ''}" data-id="${item.id}" title="Aprobar">✓</button>
                            <button type="button" class="btn-decision btn-reject" data-kind="${item.kind}" data-type="${item.type || ''}" data-id="${item.id}" title="Rechazar">✗</button>
                        </div>
                    </div>
                `).join('')
                : '<p>No hay cambios pendientes de validar.</p>';

            adminTabBody.innerHTML = `
                <h2 class="card-title">Validar cambios</h2>
                <div class="list-item">${rowsHtml}</div>
            `;
        } catch (error) {
            adminTabBody.innerHTML = `
                <h2 class="card-title">Validar cambios</h2>
                <p>No se pudieron cargar los cambios pendientes.</p>
            `;
            if (statusMessage) statusMessage.textContent = error.message;
        }
    }

    function openTab(tabName) {
        if (statusMessage) statusMessage.textContent = '';
        setActiveTab(tabName);

        if (tabName === 'cambios') {
            loadCambiosTab();
        } else {
            loadUsuariosTab();
        }
    }

    tabs.forEach((tab) => {
        tab.addEventListener('click', () => {
            openTab(tab.dataset.tab);
        });
    });

    adminContent.addEventListener('click', async (event) => {
        const target = event.target.closest('button.btn-decision');
        if (!target) return;

        try {
            const kind = target.dataset.kind;
            const id = target.dataset.id;

            //VALIDAR CAMBIOS//
            if (kind === 'vehicle' || kind === 'record') {
                const type = target.dataset.type;
                const decision = target.dataset.decision || (target.classList.contains('btn-approve') ? 'APPROVED' : 'REJECTED');
                let note = null;

                if (decision === 'REJECTED') {
                    const motivo = prompt('Motivo del rechazo (obligatorio):');
                    if (motivo === null) return;
                    if (!motivo.trim()) {
                        if (statusMessage) statusMessage.textContent = 'Debes indicar un motivo al rechazar.';
                        return;
                    }
                    note = motivo.trim();
                }

                const url = kind === 'vehicle'
                    ? `${API_BASE_URL}/admin/vehicles/${encodeURIComponent(id)}/decision`
                    : `${API_BASE_URL}/admin/records/${encodeURIComponent(type)}/${encodeURIComponent(id)}/decision`;

                const res = await fetch(url, {
                    method: 'PATCH',
                    headers: authHeaders,
                    body: JSON.stringify({ decision, note })
                });
                if (!res.ok) throw new Error(`No se pudo procesar la validación (${res.status})`);
                await loadCambiosTab();
                return;
            }

            //GESTION DE USUARIOS
            const decision = target.dataset.decision;
            if (!decision) return;

            let note = null;
            if (decision === 'REJECTED') {
                const motivo = prompt('Motivo del rechazo (obligatorio):');
                if (motivo === null) return;
                if (!motivo.trim()) {
                    if (statusMessage) statusMessage.textContent = 'Debes indicar un motivo al rechazar.';
                    return;
                }
                note = motivo.trim();
            }

            const res = await fetch(`${API_BASE_URL}/admin/technicians/${encodeURIComponent(id)}/decision`, {
                method: 'PATCH',
                headers: authHeaders,
                body: JSON.stringify({ decision, note })
            });
            if (!res.ok) throw new Error(`No se pudo procesar la decisión del técnico (${res.status})`);
            await loadUsuariosTab();
        } catch (error) {
            if (statusMessage) statusMessage.textContent = error.message;
        }
    });

    const initialTab = document.querySelector('.admin-tab.is-active')?.dataset.tab || 'usuarios';
    openTab(initialTab);
}

// --- Punto de entrada único al cargar el DOM ---
document.addEventListener('DOMContentLoaded', () => {
    updateAuthNavigation();

    if (document.getElementById('busquedaForm')) {
        initIndexPage();
    }

    if (document.getElementById('res-plate')) {
        initFichaPage();
    }

    if (document.getElementById('historyList')) {
        initHistorialPage();
    }

    if (document.getElementById('supportForm')) {
        initSupportPage();
    }

    if (document.getElementById('mantenimientoForm')) {
        initMaintenancePage();
    }
    
    if (document.getElementById('registroVehiculoForm')) {
        initRegisterVehiclePage();
    }

    if (document.getElementById('loginForm')) {
        initLoginPage();
    }

    if (document.getElementById('registroForm')) {
        initRegisterPage();
    }

    if (document.getElementById('perfilnomUsuario') || document.getElementById('btnLogout')) {
        initProfilePage();
    }

    if (document.getElementById('adminContent')) {
        initAdminPage();
    }
});