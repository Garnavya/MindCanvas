// render.js — turns state into DOM. Pure-ish: reads state, writes DOM.

import * as state from './state.js';

const taskListEl = document.getElementById('taskList');
const emptyStateEl = document.getElementById('emptyState');
const viewTitleEl = document.getElementById('viewTitle');
const viewSubtitleEl = document.getElementById('viewSubtitle');
const tagListEl = document.getElementById('tagList');

const VIEW_META = {
  all: { title: 'All tasks', subtitle: 'Every node, in order.' },
  today: { title: 'Due today', subtitle: 'What needs to land today.' },
  overdue: { title: 'Overdue', subtitle: 'Nodes drifting past their date.' },
  completed: { title: 'Completed', subtitle: 'Closed loops.' },
};

function formatDueDate(dateStr) {
  const date = new Date(dateStr + 'T00:00:00');
  const today = new Date();
  today.setHours(0, 0, 0, 0);
  const diffDays = Math.round((date - today) / 86400000);

  if (diffDays === 0) return 'Today';
  if (diffDays === 1) return 'Tomorrow';
  if (diffDays === -1) return 'Yesterday';
  return date.toLocaleDateString(undefined, { month: 'short', day: 'numeric' });
}

function taskMatchesFilter(task, filter) {
  switch (filter) {
    case 'all': return true;
    case 'today': return state.isDueToday(task);
    case 'overdue': return state.isOverdue(task);
    case 'completed': return task.completed;
    default:
      // tag filter
      if (filter.startsWith('tag:')) {
        const tag = filter.slice(4);
        return (task.tags || []).includes(tag);
      }
      return true;
  }
}

// For filtered views, we show a task if IT or any DESCENDANT matches,
// so context (parent chain) isn't lost when filtering.
function subtreeMatchesFilter(task, filter) {
  if (filter === 'all') return true;
  if (taskMatchesFilter(task, filter)) return true;
  return state.getChildren(task.id).some((child) => subtreeMatchesFilter(child, filter));
}

function buildTaskRow(task, depth, isLastChild) {
  const row = document.createElement('div');
  row.className = 'task-row';
  row.dataset.id = task.id;
  row.dataset.state = state.getTaskState(task);
  row.draggable = true;
  if (isLastChild) row.classList.add('is-last-child');

  if (task.id === state.state.focusedTaskId) {
    row.classList.add('is-focus-target');
  }

  const main = document.createElement('div');
  main.className = 'task-main';

  // Drag handle
  const handle = document.createElement('div');
  handle.className = 'task-drag-handle';
  handle.innerHTML = `<svg width="10" height="14" viewBox="0 0 10 14"><circle cx="2" cy="2" r="1.2" fill="currentColor" stroke="none"/><circle cx="8" cy="2" r="1.2" fill="currentColor" stroke="none"/><circle cx="2" cy="7" r="1.2" fill="currentColor" stroke="none"/><circle cx="8" cy="7" r="1.2" fill="currentColor" stroke="none"/><circle cx="2" cy="12" r="1.2" fill="currentColor" stroke="none"/><circle cx="8" cy="12" r="1.2" fill="currentColor" stroke="none"/></svg>`;
  main.appendChild(handle);

  // Dot
  const dotWrap = document.createElement('div');
  dotWrap.className = 'task-dot-wrap';
  const dot = document.createElement('div');
  dot.className = 'task-dot';
  dot.title = task.completed ? 'Mark incomplete' : 'Mark complete';
  dotWrap.appendChild(dot);
  main.appendChild(dotWrap);

  // Content
  const content = document.createElement('div');
  content.className = 'task-content';

  const text = document.createElement('div');
  text.className = 'task-text';
  text.contentEditable = 'true';
  text.spellcheck = false;
  text.textContent = task.text;
  content.appendChild(text);

  const meta = document.createElement('div');
  meta.className = 'task-meta';
  let hasMeta = false;

  if (task.dueDate) {
    hasMeta = true;
    const due = document.createElement('span');
    due.className = 'task-due' + (state.isOverdue(task) ? ' is-overdue' : '');
    due.innerHTML = `<svg width="11" height="11" viewBox="0 0 24 24"><rect x="3" y="5" width="18" height="16" rx="2"/><path d="M16 3v4M8 3v4M3 10h18"/></svg> ${formatDueDate(task.dueDate)}`;
    meta.appendChild(due);
  }

  if (task.tags && task.tags.length) {
    hasMeta = true;
    const tagsWrap = document.createElement('span');
    tagsWrap.className = 'task-tags';
    task.tags.forEach((tag) => {
      const tagEl = document.createElement('span');
      tagEl.className = 'task-tag';
      tagEl.innerHTML = `<span class="task-tag__dot" style="background: var(--${state.colorForTag(tag)})"></span>${tag}`;
      tagsWrap.appendChild(tagEl);
    });
    meta.appendChild(tagsWrap);
  }

  if (hasMeta) content.appendChild(meta);
  main.appendChild(content);

  // Actions
  const actions = document.createElement('div');
  actions.className = 'task-actions';
  actions.innerHTML = `
    <button class="task-action-btn" data-action="focus" title="Focus this node">
      <svg width="14" height="14" viewBox="0 0 24 24"><circle cx="12" cy="12" r="3"/><path d="M12 2v4M12 18v4M2 12h4M18 12h4"/></svg>
    </button>
    <button class="task-action-btn" data-action="add-subtask" title="Add subtask">
      <svg width="14" height="14" viewBox="0 0 24 24"><path d="M12 5v14M5 12h14"/></svg>
    </button>
    <button class="task-action-btn" data-action="due-date" title="Set due date">
      <svg width="14" height="14" viewBox="0 0 24 24"><rect x="3" y="5" width="18" height="16" rx="2"/><path d="M16 3v4M8 3v4M3 10h18"/></svg>
    </button>
    <button class="task-action-btn" data-action="add-tag" title="Add tag">
      <svg width="14" height="14" viewBox="0 0 24 24"><path d="M20.59 13.41L11 22.99a2 2 0 01-2.83 0L2.01 16.83a2 2 0 010-2.83L11.59 4.42A2 2 0 0113 3.83L21 4l.17 8a2 2 0 01-.58 1.41z"/><circle cx="16.5" cy="8.5" r="1.5"/></svg>
    </button>
    <button class="task-action-btn danger" data-action="delete" title="Delete">
      <svg width="14" height="14" viewBox="0 0 24 24"><path d="M3 6h18M8 6V4a2 2 0 012-2h4a2 2 0 012 2v2m3 0v14a2 2 0 01-2 2H7a2 2 0 01-2-2V6h14z"/></svg>
    </button>
  `;
  main.appendChild(actions);

  row.appendChild(main);

  // Children
  const children = state.getChildren(task.id);
  const filter = state.state.currentFilter;
  const visibleChildren = filter === 'all' ? children : children.filter((c) => subtreeMatchesFilter(c, filter));

  if (visibleChildren.length) {
    const childrenWrap = document.createElement('div');
    childrenWrap.className = 'task-children';
    visibleChildren.forEach((child, i) => {
      childrenWrap.appendChild(buildTaskRow(child, depth + 1, i === visibleChildren.length - 1));
    });
    row.appendChild(childrenWrap);
  }

  return row;
}

export function render() {
  const filter = state.state.currentFilter;
  const meta = VIEW_META[filter] || { title: filter.startsWith('tag:') ? `#${filter.slice(4)}` : filter, subtitle: 'Filtered view.' };
  viewTitleEl.textContent = meta.title;
  viewSubtitleEl.textContent = meta.subtitle;

  let roots = state.getRootTasks();
  if (filter !== 'all') {
    roots = roots.filter((t) => subtreeMatchesFilter(t, filter));
  }

  taskListEl.innerHTML = '';

  if (!roots.length) {
    emptyStateEl.hidden = false;
    taskListEl.hidden = true;
  } else {
    emptyStateEl.hidden = true;
    taskListEl.hidden = false;
    roots.forEach((task, i) => {
      taskListEl.appendChild(buildTaskRow(task, 0, i === roots.length - 1));
    });
  }

  renderTagSidebar();
  renderNavCounts();
  applyFocusClasses();
}

function renderTagSidebar() {
  const tags = state.getAllTags();
  tagListEl.innerHTML = '';

  if (!tags.length) {
    const empty = document.createElement('div');
    empty.className = 'sidebar__footer';
    empty.style.padding = '0 8px';
    empty.textContent = 'No tags yet';
    tagListEl.appendChild(empty);
    return;
  }

  tags.forEach((tag) => {
    const count = [...state.state.tasks.values()].filter((t) => (t.tags || []).includes(tag)).length;
    const btn = document.createElement('button');
    btn.className = 'nav-item tag-item';
    if (state.state.currentFilter === `tag:${tag}`) btn.classList.add('is-active');
    btn.dataset.filter = `tag:${tag}`;
    btn.innerHTML = `
      <span class="tag-item__left">
        <span class="nav-item__dot" style="background: var(--${state.colorForTag(tag)})"></span> ${tag}
      </span>
      <span class="tag-item__count">${count}</span>
    `;
    tagListEl.appendChild(btn);
  });
}

function renderNavCounts() {
  document.querySelectorAll('.nav-item[data-filter]').forEach((item) => {
    item.classList.toggle('is-active', item.dataset.filter === state.state.currentFilter);
  });
}

function applyFocusClasses() {
  document.querySelectorAll('.task-row').forEach((el) => el.classList.remove('is-focus-target', 'is-focus-ancestor'));
  const focusedId = state.state.focusedTaskId;
  if (!focusedId) return;

  const targetEl = taskListEl.querySelector(`.task-row[data-id="${focusedId}"]`);
  if (targetEl) targetEl.classList.add('is-focus-target');

  // Mark ancestor chain so it stays visible too
  let current = state.getTask(focusedId);
  while (current && current.parentId) {
    const ancestorEl = taskListEl.querySelector(`.task-row[data-id="${current.parentId}"]`);
    if (ancestorEl) ancestorEl.classList.add('is-focus-ancestor');
    current = state.getTask(current.parentId);
  }
}
