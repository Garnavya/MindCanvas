// events.js — wires up all user interaction: clicks, keyboard, drag/drop.

import * as state from './state.js';
import { render } from './render.js';

const taskListEl = document.getElementById('taskList');
const composerInput = document.getElementById('composerInput');
const themeToggle = document.getElementById('themeToggle');
const quickcapture = document.getElementById('quickcapture');
const quickcaptureInput = document.getElementById('quickcaptureInput');

let dragState = null; // { draggedId }

export function initEvents() {
  initComposer();
  initThemeToggle();
  initSidebarNav();
  initTaskListDelegation();
  initQuickCapture();
  initGlobalKeyboard();
}

// ----- Composer (main add-task input) -----

function initComposer() {
  composerInput.addEventListener('keydown', async (e) => {
    if (e.key === 'Enter' && composerInput.value.trim()) {
      await state.addTask({ text: composerInput.value });
      composerInput.value = '';
      render();
    }
  });
}

// ----- Theme toggle -----

function initThemeToggle() {
  const saved = localStorage.getItem('thread-theme') || 'dark';
  document.body.dataset.theme = saved;

  themeToggle.addEventListener('click', () => {
    const next = document.body.dataset.theme === 'dark' ? 'light' : 'dark';
    document.body.dataset.theme = next;
    localStorage.setItem('thread-theme', next);
  });
}

// ----- Sidebar filters -----

function initSidebarNav() {
  document.querySelector('.sidebar').addEventListener('click', (e) => {
    const navItem = e.target.closest('[data-filter]');
    if (!navItem) return;
    state.state.currentFilter = navItem.dataset.filter;
    render();
  });
}

// ----- Quick capture (keybind: /) -----

function initQuickCapture() {
  quickcaptureInput.addEventListener('keydown', async (e) => {
    if (e.key === 'Enter' && quickcaptureInput.value.trim()) {
      await state.addTask({ text: quickcaptureInput.value });
      quickcaptureInput.value = '';
      closeQuickCapture();
      render();
    } else if (e.key === 'Escape') {
      closeQuickCapture();
    }
  });

  quickcapture.addEventListener('click', (e) => {
    if (e.target === quickcapture) closeQuickCapture();
  });
}

function openQuickCapture() {
  quickcapture.hidden = false;
  quickcaptureInput.value = '';
  quickcaptureInput.focus();
}

function closeQuickCapture() {
  quickcapture.hidden = true;
  quickcaptureInput.blur();
}

// ----- Global keyboard -----

function initGlobalKeyboard() {
  document.addEventListener('keydown', (e) => {
    const isTypingContext = e.target.matches('input, [contenteditable="true"]');

    // Quick capture trigger
    if (e.key === '/' && !isTypingContext && quickcapture.hidden) {
      e.preventDefault();
      openQuickCapture();
      return;
    }

    // Exit focus mode
    if (e.key === 'Escape' && state.state.focusedTaskId) {
      exitFocusMode();
      return;
    }

    // Indent / outdent while editing a task
    if (e.target.matches('.task-text') && e.key === 'Tab') {
      e.preventDefault();
      const row = e.target.closest('.task-row');
      const id = row.dataset.id;
      handleIndentOutdent(id, e.shiftKey, e.target);
    }
  });
}

async function handleIndentOutdent(id, isOutdent, textEl) {
  const success = isOutdent ? await state.outdentTask(id) : await state.indentTask(id);
  if (success) {
    render();
    // Restore focus + cursor to the same task's text after re-render
    requestAnimationFrame(() => {
      const newRow = taskListEl.querySelector(`.task-row[data-id="${id}"] .task-text`);
      if (newRow) {
        newRow.focus();
        placeCursorAtEnd(newRow);
      }
    });
  }
}

function placeCursorAtEnd(el) {
  const range = document.createRange();
  range.selectNodeContents(el);
  range.collapse(false);
  const sel = window.getSelection();
  sel.removeAllRanges();
  sel.addRange(range);
}

// ----- Task list event delegation (clicks, edits, drag) -----

function initTaskListDelegation() {
  taskListEl.addEventListener('click', handleTaskListClick);
  taskListEl.addEventListener('keydown', handleTaskListKeydown);
  taskListEl.addEventListener('blur', handleTaskTextBlur, true);

  taskListEl.addEventListener('dragstart', handleDragStart);
  taskListEl.addEventListener('dragover', handleDragOver);
  taskListEl.addEventListener('dragleave', handleDragLeave);
  taskListEl.addEventListener('drop', handleDrop);
  taskListEl.addEventListener('dragend', handleDragEnd);
}

async function handleTaskListClick(e) {
  const row = e.target.closest('.task-row');
  if (!row) return;
  const id = row.dataset.id;

  // Toggle complete via dot
  if (e.target.closest('.task-dot')) {
    await state.toggleComplete(id);
    render();
    return;
  }

  // Action buttons
  const actionBtn = e.target.closest('[data-action]');
  if (actionBtn) {
    const action = actionBtn.dataset.action;
    if (action === 'delete') {
      await state.deleteTaskCascade(id);
      render();
    } else if (action === 'focus') {
      enterFocusMode(id);
    } else if (action === 'add-subtask') {
      const child = await state.addTask({ text: 'New subtask', parentId: id });
      render();
      requestAnimationFrame(() => {
        const el = taskListEl.querySelector(`.task-row[data-id="${child.id}"] .task-text`);
        if (el) {
          selectAllText(el);
          el.focus();
        }
      });
    } else if (action === 'due-date') {
      promptDueDate(id);
    } else if (action === 'add-tag') {
      promptAddTag(id);
    }
    return;
  }
}

function selectAllText(el) {
  const range = document.createRange();
  range.selectNodeContents(el);
  const sel = window.getSelection();
  sel.removeAllRanges();
  sel.addRange(range);
}

async function promptDueDate(id) {
  const task = state.getTask(id);
  const current = task.dueDate || '';
  const input = window.prompt('Due date (YYYY-MM-DD), empty to clear:', current);
  if (input === null) return;
  const trimmed = input.trim();
  if (!trimmed) {
    await state.updateTask(id, { dueDate: null });
  } else if (/^\d{4}-\d{2}-\d{2}$/.test(trimmed)) {
    await state.updateTask(id, { dueDate: trimmed });
  } else {
    alert('Please use the format YYYY-MM-DD');
    return;
  }
  render();
}

async function promptAddTag(id) {
  const input = window.prompt('Add tag:');
  if (!input || !input.trim()) return;
  const task = state.getTask(id);
  state.addTagToTask(task, input);
  await state.updateTask(id, { tags: task.tags });
  render();
}

function handleTaskListKeydown(e) {
  if (e.target.matches('.task-text') && e.key === 'Enter') {
    e.preventDefault();
    e.target.blur(); // commit on Enter
  }
}

async function handleTaskTextBlur(e) {
  if (!e.target.matches('.task-text')) return;
  const row = e.target.closest('.task-row');
  const id = row.dataset.id;
  const newText = e.target.textContent.trim();
  const task = state.getTask(id);
  if (newText && newText !== task.text) {
    await state.updateTask(id, { text: newText });
  } else if (!newText) {
    e.target.textContent = task.text; // revert empty edits
  }
}

// ----- Drag and drop (reorder within siblings only) -----

function handleDragStart(e) {
  const row = e.target.closest('.task-row');
  if (!row) return;
  dragState = { draggedId: row.dataset.id };
  row.classList.add('is-dragging');
  e.dataTransfer.effectAllowed = 'move';
  e.dataTransfer.setData('text/plain', row.dataset.id);
}

function handleDragOver(e) {
  if (!dragState) return;
  const row = e.target.closest('.task-row');
  if (!row || row.dataset.id === dragState.draggedId) return;

  const draggedTask = state.getTask(dragState.draggedId);
  const targetTask = state.getTask(row.dataset.id);
  if (!draggedTask || !targetTask || draggedTask.parentId !== targetTask.parentId) return; // siblings only

  e.preventDefault();
  e.dataTransfer.dropEffect = 'move';
  clearDragOverStyles();
  row.classList.add('drag-over');
}

function handleDragLeave(e) {
  const row = e.target.closest('.task-row');
  if (row) row.classList.remove('drag-over');
}

async function handleDrop(e) {
  if (!dragState) return;
  const row = e.target.closest('.task-row');
  if (!row) return;
  e.preventDefault();

  const targetId = row.dataset.id;
  const draggedTask = state.getTask(dragState.draggedId);
  const targetTask = state.getTask(targetId);

  if (draggedTask && targetTask && draggedTask.parentId === targetTask.parentId && targetId !== dragState.draggedId) {
    await state.reorderTask(dragState.draggedId, targetId, 'after');
    render();
  }

  clearDragOverStyles();
}

function handleDragEnd() {
  clearDragOverStyles();
  document.querySelectorAll('.task-row.is-dragging').forEach((el) => el.classList.remove('is-dragging'));
  dragState = null;
}

function clearDragOverStyles() {
  document.querySelectorAll('.task-row.drag-over').forEach((el) => el.classList.remove('drag-over'));
}

// ----- Focus mode -----

function enterFocusMode(id) {
  state.state.focusedTaskId = id;
  document.body.classList.add('is-focused');
  render();
}

function exitFocusMode() {
  state.state.focusedTaskId = null;
  document.body.classList.remove('is-focused');
  render();
}
