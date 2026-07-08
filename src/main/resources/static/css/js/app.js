// ========================================
// FaceAuth - Enhanced Frontend JavaScript
// Version 2.0 - Production Ready
// ========================================

// Configuration
const CONFIG = {
    BASE_URL: 'http://localhost:8080',  // WICHTIG: Absolute URL für CSP Fix!
    API_ENDPOINTS: {
        REGISTER: '/api/v1/auth/register-face',
        LOGIN: '/api/v1/auth/login-face',
        LOGIN_SIMPLE: '/api/v1/auth/login-simple',
        HEALTH: '/api/v1/auth/health',
        CHECK_FACE: '/api/v1/auth/check-face'
    },
    CAMERA_CONFIG: {
        video: {
            width: { ideal: 640 },
            height: { ideal: 480 },
            facingMode: 'user'
        },
        audio: false
    }
};

// Global Variables
let videoStream = null;
let isWebcamReady = false;
let registeredEmail = null;

// DOM Elements (cached for performance)
const elements = {
    video: null,
    canvas: null,
    context: null,
    resultDiv: null,
    emailInput: null,
    passwordInput: null
};

// ========================================
// Initialization
// ========================================

document.addEventListener('DOMContentLoaded', async function() {
    console.log('🚀 FaceAuth App Initializing...');

    // Cache DOM elements
    elements.video = document.getElementById('video');
    elements.canvas = document.getElementById('canvas');
    elements.context = elements.canvas ? elements.canvas.getContext('2d') : null;
    elements.resultDiv = document.getElementById('result');
    elements.emailInput = document.getElementById('email');
    elements.passwordInput = document.getElementById('password');

    // Initialize app
    await initializeApp();
});

async function initializeApp() {
    // 1. Check server health
    const serverStatus = await checkServerHealth();
    if (!serverStatus) {
        showResult('⚠️ Server is offline! Please start the backend.', false);
        return;
    }

    // 2. Initialize webcam
    await initializeWebcam();

    // 3. Set up event listeners
    setupEventListeners();

    // 4. Load saved data
    loadSavedData();

    console.log('✅ FaceAuth App Ready!');
}

// ========================================
// Server Communication
// ========================================

async function checkServerHealth() {
    try {
        const response = await fetch(`${CONFIG.BASE_URL}${CONFIG.API_ENDPOINTS.HEALTH}`);
        const data = await response.json();

        if (data.status === 'UP') {
            console.log('✅ Server is online:', data);
            showResult('✅ Connected to server', true);
            return true;
        }
    } catch (error) {
        console.error('❌ Server connection failed:', error);
        return false;
    }
    return false;
}

// ========================================
// Webcam Management
// ========================================

async function initializeWebcam() {
    if (!elements.video) {
        console.warn('Video element not found');
        return;
    }

    try {
        console.log('📷 Requesting webcam access...');
        videoStream = await navigator.mediaDevices.getUserMedia(CONFIG.CAMERA_CONFIG);

        elements.video.srcObject = videoStream;

        // Wait for video to be ready
        elements.video.onloadedmetadata = () => {
            console.log('✅ Webcam initialized successfully');
            isWebcamReady = true;
            showResult('📷 Camera ready!', true);

            // Update canvas size to match video
            if (elements.canvas) {
                elements.canvas.width = elements.video.videoWidth || 640;
                elements.canvas.height = elements.video.videoHeight || 480;
            }
        };

    } catch (error) {
        console.error('❌ Webcam initialization failed:', error);
        handleWebcamError(error);
    }
}

function handleWebcamError(error) {
    let message = 'Camera access denied';

    if (error.name === 'NotFoundError') {
        message = '📷 No camera found. Please connect a webcam.';
    } else if (error.name === 'NotAllowedError') {
        message = '❌ Camera access denied. Please allow camera permission.';
    } else if (error.name === 'NotReadableError') {
        message = '⚠️ Camera is already in use by another application.';
    }

    showResult(message, false);

    // Add fallback file upload
    addFileUploadFallback();
}

function addFileUploadFallback() {
    const fallbackHTML = `
        <div style="margin-top: 20px; padding: 15px; background: #f8f9fa; border-radius: 5px;">
            <p>📁 No camera? Upload a photo instead:</p>
            <input type="file" id="faceFile" accept="image/*" onchange="handleFileUpload(event)">
        </div>
    `;

    if (elements.resultDiv) {
        elements.resultDiv.insertAdjacentHTML('afterend', fallbackHTML);
    }
}

async function handleFileUpload(event) {
    const file = event.target.files[0];
    if (!file) return;

    const email = elements.emailInput?.value;
    const password = elements.passwordInput?.value;

    if (!email || !password) {
        showResult('Please enter email and password first', false);
        return;
    }

    const formData = new FormData();
    formData.append('email', email);
    formData.append('password', password);
    formData.append('face', file, 'face.jpg');

    await registerUser(formData);
}

// ========================================
// Image Capture
// ========================================

async function captureImage() {
    if (!isWebcamReady || !elements.video || !elements.canvas) {
        throw new Error('Webcam not ready');
    }

    // Draw current video frame to canvas
    elements.context.drawImage(
        elements.video,
        0, 0,
        elements.canvas.width,
        elements.canvas.height
    );

    // Convert to blob
    return new Promise((resolve, reject) => {
        elements.canvas.toBlob(
            (blob) => {
                if (blob) {
                    console.log('📸 Image captured, size:', blob.size);
                    resolve(blob);
                } else {
                    reject(new Error('Failed to capture image'));
                }
            },
            'image/jpeg',
            0.95  // Quality
        );
    });
}

// ========================================
// Registration Functions
// ========================================

async function captureAndRegister() {
    const email = elements.emailInput?.value?.trim();
    const password = elements.passwordInput?.value;

    // Validation
    if (!email || !password) {
        showResult('⚠️ Please enter email and password', false);
        return;
    }

    if (!validateEmail(email)) {
        showResult('⚠️ Please enter a valid email', false);
        return;
    }

    if (password.length < 6) {
        showResult('⚠️ Password must be at least 6 characters', false);
        return;
    }

    try {
        showResult('📸 Capturing face...', true);

        let imageBlob;
        if (isWebcamReady) {
            imageBlob = await captureImage();
        } else {
            // Use dummy image for testing
            imageBlob = new Blob(['dummy'], {type: 'image/jpeg'});
            console.log('Using dummy image (webcam not available)');
        }

        const formData = new FormData();
        formData.append('email', email);
        formData.append('password', password);
        formData.append('face', imageBlob, 'face.jpg');

        await registerUser(formData);

    } catch (error) {
        console.error('Registration error:', error);
        showResult(`❌ Registration failed: ${error.message}`, false);
    }
}

async function registerUser(formData) {
    showResult('⏳ Processing registration...', true);

    try {
        const response = await fetch(
            `${CONFIG.BASE_URL}${CONFIG.API_ENDPOINTS.REGISTER}`,
            {
                method: 'POST',
                body: formData
            }
        );

        const data = await response.json();
        console.log('Registration response:', data);

        if (response.ok && data.success) {
            // Success!
            const token = data.token || '';
            const message = `✅ Registration successful!\n` +
                          `Email: ${data.email}\n` +
                          `User ID: ${data.userId}\n` +
                          `Token: ${token.substring(0, 20)}...`;

            showResult(message, true);

            // Save data
            localStorage.setItem('token', token);
            localStorage.setItem('userEmail', data.email);
            registeredEmail = data.email;

            // Clear form
            if (elements.passwordInput) elements.passwordInput.value = '';

            // Auto-fill login
            setTimeout(() => {
                if (elements.emailInput) {
                    elements.emailInput.value = data.email;
                }
            }, 2000);

        } else {
            // Registration failed
            const errorMsg = data.message || 'Registration failed';
            showResult(`❌ ${errorMsg}`, false);
        }

    } catch (error) {
        console.error('Network error:', error);
        showResult(`❌ Network error: ${error.message}`, false);
    }
}

// ========================================
// Login Functions
// ========================================

async function captureAndLogin() {
    try {
        showResult('📸 Capturing face for login...', true);

        let imageBlob;
        if (isWebcamReady) {
            imageBlob = await captureImage();
        } else {
            imageBlob = new Blob(['dummy'], {type: 'image/jpeg'});
            console.log('Using dummy image for login');
        }

        const formData = new FormData();
        formData.append('face', imageBlob, 'face.jpg');

        const response = await fetch(
            `${CONFIG.BASE_URL}${CONFIG.API_ENDPOINTS.LOGIN}`,
            {
                method: 'POST',
                body: formData
            }
        );

        const data = await response.json();
        console.log('Login response:', data);

        if (response.ok) {
            const message = `✅ Login successful!\n` +
                          `Welcome ${data.email || 'User'}!\n` +
                          `Mode: ${data.mode || 'production'}`;

            showResult(message, true);

            // Save token
            if (data.token) {
                localStorage.setItem('token', data.token);
            }

            // Redirect to dashboard (if exists)
            if (data.email) {
                setTimeout(() => {
                    // Check if dashboard exists before redirecting
                    fetch('/dashboard')
                        .then(response => {
                            if (response.ok) {
                                window.location.href = '/dashboard';
                            }
                        })
                        .catch(() => {
                            console.log('Dashboard not available');
                        });
                }, 2000);
            }

        } else {
            const errorMsg = data.error || 'Face not recognized';
            showResult(`❌ ${errorMsg}`, false);
        }

    } catch (error) {
        console.error('Login error:', error);
        showResult(`❌ Login error: ${error.message}`, false);
    }
}

// Simple password login (for testing)
async function simpleLogin() {
    const email = elements.emailInput?.value?.trim();
    const password = elements.passwordInput?.value;

    if (!email || !password) {
        showResult('⚠️ Please enter email and password', false);
        return;
    }

    const formData = new FormData();
    formData.append('email', email);
    formData.append('password', password);

    try {
        const response = await fetch(
            `${CONFIG.BASE_URL}${CONFIG.API_ENDPOINTS.LOGIN_SIMPLE}`,
            {
                method: 'POST',
                body: formData
            }
        );

        const data = await response.json();

        if (response.ok) {
            showResult(`✅ Login successful! Token: ${data.token?.substring(0, 20)}...`, true);
            localStorage.setItem('token', data.token);
        } else {
            showResult(`❌ ${data.error || 'Login failed'}`, false);
        }

    } catch (error) {
        showResult(`❌ Error: ${error.message}`, false);
    }
}

// ========================================
// Helper Functions
// ========================================

function showResult(message, success) {
    if (!elements.resultDiv) return;

    elements.resultDiv.className = success ? 'success' : 'error';
    elements.resultDiv.textContent = message;

    // Auto-hide success messages after 5 seconds
    if (success) {
        setTimeout(() => {
            elements.resultDiv.textContent = '';
        }, 5000);
    }

    console.log(success ? '✅' : '❌', message);
}

function validateEmail(email) {
    const re = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    return re.test(email);
}

function loadSavedData() {
    const savedEmail = localStorage.getItem('userEmail');
    if (savedEmail && elements.emailInput) {
        elements.emailInput.value = savedEmail;
    }
}

function setupEventListeners() {
    // Add keyboard shortcuts
    document.addEventListener('keydown', (e) => {
        if (e.ctrlKey && e.key === 'r') {
            e.preventDefault();
            captureAndRegister();
        } else if (e.ctrlKey && e.key === 'l') {
            e.preventDefault();
            captureAndLogin();
        }
    });
}

// ========================================
// Public API (für Testing in Console)
// ========================================

window.FaceAuth = {
    register: captureAndRegister,
    login: captureAndLogin,
    simpleLogin: simpleLogin,
    checkHealth: checkServerHealth,
    captureImage: captureImage,
    config: CONFIG
};

console.log('💡 Tip: Use window.FaceAuth to access functions from console');
console.log('Example: FaceAuth.register() or FaceAuth.checkHealth()');