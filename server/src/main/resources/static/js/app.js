// Initialize highlight.js for code syntax highlighting
document.addEventListener('DOMContentLoaded', function() {
    // Load highlight.js from CDN dynamically
    if (typeof hljs === 'undefined') {
        const link = document.createElement('link');
        link.rel = 'stylesheet';
        link.href = 'https://cdnjs.cloudflare.com/ajax/libs/highlight.js/11.7.0/styles/github-dark.min.css';
        document.head.appendChild(link);

        const script = document.createElement('script');
        script.src = 'https://cdnjs.cloudflare.com/ajax/libs/highlight.js/11.7.0/highlight.min.js';
        script.onload = function() {
            const kotlinScript = document.createElement('script');
            kotlinScript.src = 'https://cdnjs.cloudflare.com/ajax/libs/highlight.js/11.7.0/languages/kotlin.min.js';
            kotlinScript.onload = function() {
                hljs.highlightAll();
            };
            document.head.appendChild(kotlinScript);
        };
        document.head.appendChild(script);
    } else {
        hljs.highlightAll();
    }

    if (document.querySelector('.profile-layout')) {
        initializeProfileTabs();
    }

    if (document.getElementById('toggle-lesson-form')) {
        initializeAdminLessonForm();
    }

    // Add interactive features
    initializeProgressBars();
    initializeCodeExamples();
    initializeExamplesNavigation();
    initializeExerciseToggles();
    initializeCodeCopyButtons();

    if (document.querySelector('form[action*="/admin/lessons"]') &&
        document.querySelector('form[action*="/update"]')) {
        initializeEditFormCounters();
    }
});

document.addEventListener('DOMContentLoaded', function() {
    KotlinPlayground('code')
    initializeCertificateFeatures();
})
function initializeProgressBars() {
    // Animate progress bars when they come into view
    const progressBars = document.querySelectorAll('.progress-fill');
    progressBars.forEach(bar => {
        const width = bar.style.width;
        bar.style.width = '0%';
        setTimeout(() => {
            bar.style.width = width;
        }, 100);
    });
}

// Certificate functionality
function initializeCertificateFeatures() {
    // Auto-print certificate when viewing
    const urlParams = new URLSearchParams(window.location.search);
    if (urlParams.has('print') && document.querySelector('.certificate')) {
        window.print();
    }

    // Certificate celebration effect
    const certificateEarned = document.querySelector('.certificate-earned');
    if (certificateEarned) {
        setTimeout(() => {
            certificateEarned.classList.remove('certificate-earned');
        }, 2000);
    }
}

// Print certificate function
function printCertificate(certificateId) {
    const printWindow = window.open(`/certificate/${certificateId}?print=true`, '_blank');
    if (printWindow) {
        printWindow.addEventListener('load', function() {
            printWindow.print();
        });
    }
}

// Download certificate as PDF (placeholder for future implementation)
function downloadCertificatePdf(certificateId) {
    // This would be implemented with a PDF generation service
    window.location.href = `/certificate/${certificateId}/download`;
}


// Profile page tab functionality
function initializeProfileTabs() {
    const tabs = document.querySelectorAll('.tab');
    const tabContents = document.querySelectorAll('.tab-content');

    tabs.forEach(tab => {
        tab.addEventListener('click', () => {
            const target = tab.dataset.tab;

            // Update active tab
            tabs.forEach(t => t.classList.remove('active'));
            tab.classList.add('active');

            // Update active content
            tabContents.forEach(content => content.classList.remove('active'));
            document.getElementById(`${target}-tab`).classList.add('active');
        });
    });
}


// Admin functionality
function initializeAdminDashboard() {
    // Tab functionality
    const tabButtons = document.querySelectorAll('.tab-button');
    const tabContents = document.querySelectorAll('.tab-content');

    tabButtons.forEach(button => {
        button.addEventListener('click', () => {
            const target = button.dataset.tab;

            // Update buttons
            tabButtons.forEach(btn => btn.classList.remove('active'));
            button.classList.add('active');

            // Update contents
            tabContents.forEach(content => content.classList.remove('active'));
            document.getElementById(`${target}-tab`).classList.add('active');
        });
    });

    // Confirm delete actions
    const deleteButtons = document.querySelectorAll('.btn-danger');
    deleteButtons.forEach(button => {
        button.addEventListener('click', (e) => {
            if (!confirm('Are you sure you want to delete this item? This action cannot be undone.')) {
                e.preventDefault();
            }
        });
    });

    // Toggle lesson form
    const toggleLessonForm = document.getElementById('toggle-lesson-form');
    const lessonForm = document.getElementById('lesson-form');

    if (toggleLessonForm && lessonForm) {
        toggleLessonForm.addEventListener('click', () => {
            lessonForm.classList.toggle('hidden');
        });
    }

    // Form validation
    const forms = document.querySelectorAll('form');
    forms.forEach(form => {
        form.addEventListener('submit', (e) => {
            if (!validateForm(form)) {
                e.preventDefault();
            }
        });
    });
}

// Initialize admin dashboard when DOM is loaded
document.addEventListener('DOMContentLoaded', function() {
    // ... existing code ...
    initializeCertificateFeatures();
    // Initialize admin features if on admin page
    if (document.querySelector('.admin-dashboard')) {
        initializeAdminDashboard();
    }
});

// Enhanced form validation for admin forms
function validateAdminForm(form) {
    let isValid = true;
    const inputs = form.querySelectorAll('input[required], textarea[required], select[required]');

    inputs.forEach(input => {
        if (!input.value.trim()) {
            input.style.borderColor = '#dc3545';
            isValid = false;

            // Add error message
            let errorMessage = input.parentNode.querySelector('.error-message');
            if (!errorMessage) {
                errorMessage = document.createElement('div');
                errorMessage.className = 'error-message';
                errorMessage.style.color = '#dc3545';
                errorMessage.style.fontSize = '0.8rem';
                errorMessage.style.marginTop = '0.25rem';
                input.parentNode.appendChild(errorMessage);
            }
            errorMessage.textContent = 'This field is required';
        } else {
            input.style.borderColor = '';
            const errorMessage = input.parentNode.querySelector('.error-message');
            if (errorMessage) {
                errorMessage.remove();
            }
        }
    });

    // Validate price
    const priceInput = form.querySelector('input[name="price"]');
    if (priceInput && priceInput.value) {
        const price = parseFloat(priceInput.value);
        if (isNaN(price) || price < 0) {
            priceInput.style.borderColor = '#dc3545';
            isValid = false;
        }
    }

    return isValid;
}

function initializeExamplesNavigation() {
    const prevExampleBtn = document.getElementById('prev-example');
    const nextExampleBtn = document.getElementById('next-example');
    const examples = document.querySelectorAll('.example-card');

    if (examples.length <= 1) return;

    let currentExampleIndex = 0;
    const exampleCounter = document.querySelector('.examples-nav span');

    function updateExampleNavigation() {
        examples.forEach((example, index) => {
            example.classList.toggle('current-example', index === currentExampleIndex);
            example.classList.toggle('other-example', index !== currentExampleIndex);
        });

        prevExampleBtn.disabled = currentExampleIndex === 0;
        nextExampleBtn.disabled = currentExampleIndex === examples.length - 1;

        if (exampleCounter) {
            exampleCounter.textContent = `Example ${currentExampleIndex + 1} of ${examples.length}`;
        }
    }

    if (prevExampleBtn) {
        prevExampleBtn.addEventListener('click', () => {
            if (currentExampleIndex > 0) {
                currentExampleIndex--;
                updateExampleNavigation();
            }
        });
    }

    if (nextExampleBtn) {
        nextExampleBtn.addEventListener('click', () => {
            if (currentExampleIndex < examples.length - 1) {
                currentExampleIndex++;
                updateExampleNavigation();
            }
        });
    }
}

function initializeExercisesNavigation() {
    const prevExerciseBtn = document.getElementById('prev-exercise');
    const nextExerciseBtn = document.getElementById('next-exercise');
    const exercises = document.querySelectorAll('.exercise-card');

    if (exercises.length <= 1) return;

    let currentExerciseIndex = 0;
    const exerciseCounter = document.querySelector('.exercises-nav span');

    function updateExerciseNavigation() {
        exercises.forEach((exercise, index) => {
            exercise.classList.toggle('current-exercise', index === currentExerciseIndex);
            exercise.classList.toggle('other-exercise', index !== currentExerciseIndex);
        });

        prevExerciseBtn.disabled = currentExerciseIndex === 0;
        nextExerciseBtn.disabled = currentExerciseIndex === exercises.length - 1;

        if (exerciseCounter) {
            exerciseCounter.textContent = `Exercise ${currentExerciseIndex + 1} of ${exercises.length}`;
        }
    }

    if (prevExerciseBtn) {
        prevExerciseBtn.addEventListener('click', () => {
            if (currentExerciseIndex > 0) {
                currentExerciseIndex--;
                updateExerciseNavigation();
            }
        });
    }

    if (nextExerciseBtn) {
        nextExerciseBtn.addEventListener('click', () => {
            if (currentExerciseIndex < exercises.length - 1) {
                currentExerciseIndex++;
                updateExerciseNavigation();
            }
        });
    }
}

// Toggle hints and solutions
function initializeExerciseToggles() {
    // Hint toggles
    document.querySelectorAll('.hint-toggle').forEach(toggle => {
        toggle.addEventListener('click', function() {
            const index = this.getAttribute('data-exercise-index');
            const hintContent = document.querySelector(`.hint-content[data-exercise-index="${index}"]`);
            if (hintContent) {
                hintContent.classList.toggle('show');
                this.textContent = hintContent.classList.contains('show') ? '💡 Hide Hint' : '💡 Show Hint';
            }
        });
    });

    // Solution toggles
    document.querySelectorAll('.solution-toggle').forEach(toggle => {
        toggle.addEventListener('click', function() {
            const index = this.getAttribute('data-exercise-index');
            const solutionContent = document.querySelector(`.solution-content[data-exercise-index="${index}"]`);
            if (solutionContent) {
                solutionContent.classList.toggle('show');
                this.textContent = solutionContent.classList.contains('show') ? '📝 Hide Solution' : '📝 Show Solution';
            }
        });
    });
}

// Enhanced code copying
function initializeCodeCopyButtons() {
    document.querySelectorAll('.code-block-wrapper').forEach(wrapper => {
        const codeBlock = wrapper.querySelector('.code-block');
        if (!codeBlock) return;

        const copyButton = document.createElement('button');
        copyButton.className = 'copy-btn';
        copyButton.textContent = 'Copy';
        wrapper.style.position = 'relative';
        wrapper.appendChild(copyButton);

        copyButton.addEventListener('click', async function() {
            const code = codeBlock.textContent;
            try {
                await navigator.clipboard.writeText(code);
                copyButton.textContent = 'Copied!';
                setTimeout(() => {
                    copyButton.textContent = 'Copy';
                }, 2000);
            } catch (err) {
                console.error('Failed to copy code: ', err);
                copyButton.textContent = 'Failed';
                setTimeout(() => {
                    copyButton.textContent = 'Copy';
                }, 2000);
            }
        });
    });
}

// Enhanced admin lesson form dynamic functionality for edit pages
let exampleCount = 0;
let exerciseCount = 0;

function initializeEditFormCounters() {
    // Count existing examples and exercises for edit forms
    const examplesContainer = document.getElementById('examples-container');
    const exercisesContainer = document.getElementById('exercises-container');

    if (examplesContainer) {
        exampleCount = examplesContainer.querySelectorAll('.example-form').length;
    }

    if (exercisesContainer) {
        exerciseCount = exercisesContainer.querySelectorAll('.exercise-form').length;
    }
}

function addExample() {
    const examplesContainer = document.getElementById('examples-container');

    const exampleHtml = `
        <div class="example-form">
            <div class="form-row">
                <div class="form-group">
                    <label class="form-label">Example Title</label>
                    <input type="text" name="examples[${exampleCount}].title" class="form-input" required>
                </div>
                <div class="form-group">
                    <label class="form-label">Order</label>
                    <input type="number" name="examples[${exampleCount}].order" class="form-input" value="${exampleCount + 1}" required min="1">
                </div>
            </div>
            <div class="form-group">
                <label class="form-label">Code</label>
                <textarea name="examples[${exampleCount}].code" class="form-textarea" rows="6" required></textarea>
            </div>
            <div class="form-group">
                <label class="form-label">Explanation (Optional)</label>
                <textarea name="examples[${exampleCount}].explanation" class="form-textarea" rows="3"></textarea>
            </div>
            <div class="form-actions">
                <button type="button" class="btn-remove" onclick="removeExample(this)">Remove Example</button>
            </div>
        </div>
    `;

    examplesContainer.insertAdjacentHTML('beforeend', exampleHtml);
    exampleCount++;
}

function removeExample(button) {
    const exampleForm = button.closest('.example-form');
    if (exampleForm) {
        exampleForm.remove();
        // Re-index the remaining examples
        reindexExamples();
    }
}

function addExercise() {
    const exercisesContainer = document.getElementById('exercises-container');

    const exerciseHtml = `
        <div class="exercise-form">
            <div class="form-row">
                <div class="form-group">
                    <label class="form-label">Exercise Title</label>
                    <input type="text" name="exercises[${exerciseCount}].title" class="form-input" required>
                </div>
                <div class="form-group">
                    <label class="form-label">Order</label>
                    <input type="number" name="exercises[${exerciseCount}].order" class="form-input" value="${exerciseCount + 1}" required min="1">
                </div>
            </div>
            <div class="form-group">
                <label class="form-label">Problem Statement</label>
                <textarea name="exercises[${exerciseCount}].problem" class="form-textarea" rows="4" required></textarea>
            </div>
            <div class="form-group">
                <label class="form-label">Solution</label>
                <textarea name="exercises[${exerciseCount}].solution" class="form-textarea" rows="6" required></textarea>
            </div>
            <div class="form-group">
                <label class="form-label">Hint (Optional)</label>
                <textarea name="exercises[${exerciseCount}].hint" class="form-textarea" rows="2"></textarea>
            </div>
            <div class="form-actions">
                <button type="button" class="btn-remove" onclick="removeExercise(this)">Remove Exercise</button>
            </div>
        </div>
    `;

    exercisesContainer.insertAdjacentHTML('beforeend', exerciseHtml);
    exerciseCount++;
}

function removeExercise(button) {
    const exerciseForm = button.closest('.exercise-form');
    if (exerciseForm) {
        exerciseForm.remove();
        // Re-index the remaining exercises
        reindexExercises();
    }
}

function reindexExamples() {
    const examplesContainer = document.getElementById('examples-container');
    const exampleForms = examplesContainer.querySelectorAll('.example-form');

    exampleForms.forEach((form, index) => {
        // Update all input names with new index
        const inputs = form.querySelectorAll('input, textarea');
        inputs.forEach(input => {
            const name = input.getAttribute('name');
            if (name) {
                const newName = name.replace(/examples\[\d+\]/, `examples[${index}]`);
                input.setAttribute('name', newName);
            }
        });

        // Update order field value
        const orderInput = form.querySelector('input[name*="order"]');
        if (orderInput) {
            orderInput.value = index + 1;
        }
    });

    exampleCount = exampleForms.length;
}

function reindexExercises() {
    const exercisesContainer = document.getElementById('exercises-container');
    const exerciseForms = exercisesContainer.querySelectorAll('.exercise-form');

    exerciseForms.forEach((form, index) => {
        // Update all input names with new index
        const inputs = form.querySelectorAll('input, textarea');
        inputs.forEach(input => {
            const name = input.getAttribute('name');
            if (name) {
                const newName = name.replace(/exercises\[\d+\]/, `exercises[${index}]`);
                input.setAttribute('name', newName);
            }
        });

        // Update order field value
        const orderInput = form.querySelector('input[name*="order"]');
        if (orderInput) {
            orderInput.value = index + 1;
        }
    });

    exerciseCount = exerciseForms.length;
}