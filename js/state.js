// state.js — in-memory state + mutation helpers
// Single source of truth for the task tree while the app is running.
// Every mutation here also persists to IndexedDB via db.js.

import * as db from './db.js';

export const state = {
  tasks: new Map(),      // id -> task object
  currentFilter: 'all',  // 'all' | 'today' | 'overdue' | 'completed' | tagId
  focusedTaskId: null,   // task id currently in focus mode, or null
};

const TAG_COLORS = ['tag-1', 'tag-2', 'tag-3', 'tag-4', 'tag-5', 'tag-6'];

function uid() {
  return 'tsk_' + Date.now().toString(36) + Math.random().toString(36).slice(2, 8);
}

export function colorForTag(tagName) {
  // Deterministic color assignment based on tag name hash
  let hash = 0;
  for (let i = 0; i < tagName.length; i++) hash = tagName.charCodeAt(i) + ((hash << 5) - hash);
  return TAG_COLORS[Math.abs(hash) % TAG_COLORS.length];
}

export async function loadAll() {
  const tasks = await db.getAllTasks();
  state.tasks.clear();
  tasks.forEach((t) => state.tasks.set(t.id, t));
}

export function getChildren(parentId) {
  return [...state.tasks.values()]
    .filter((t) => t.parentId === parentId)
    .sort((a, b) => a.order - b.order);
}

export function getRootTasks() {
  return getChildren(null);
}

export function getTask(id) {
  return state.tasks.get(id);
}

export function getAllTags() {
  const tagSet = new Set();
  state.tasks.forEach((t) => (t.tags || []).forEach((tag) => tagSet.add(tag)));
  return [...tagSet].sort();
}

export function isOverdue(task) {
  if (!task.dueDate || task.completed) return false;
  const due = new Date(task.dueDate + 'T23:59:59');
  return due.getTime() < Date.now();
}

export function isDueToday(task) {
  if (!task.dueDate) return false;
  const today = new Date().toISOString().slice(0, 10);
  return task.dueDate === today;
}

export function getTaskState(task) {
  if (task.completed) return 'completed';
  if (isOverdue(task)) return 'overdue';
  return 'active';
}

// ----- Mutations -----

export async function addTask({ text, parentId = null, dueDate = null, tags = [] }) {
  const siblings = getChildren(parentId);
  const maxOrder = siblings.length ? Math.max(...siblings.map((s) => s.order)) : -1;

  const task = {
    id: uid(),
    text: text.trim(),
    completed: false,
    createdAt: Date.now(),
    dueDate,
    tags,
    parentId,
    order: maxOrder + 1,
  };

  state.tasks.set(task.id, task);
  await db.putTask(task);
  return task;
}

export async function updateTask(id, changes) {
  const task = state.tasks.get(id);
  if (!task) return null;
  Object.assign(task, changes);
  await db.putTask(task);
  return task;
}

export async function toggleComplete(id) {
  const task = state.tasks.get(id);
  if (!task) return null;
  task.completed = !task.completed;
  await db.putTask(task);
  return task;
}

function collectDescendantIds(id, acc = []) {
  getChildren(id).forEach((child) => {
    acc.push(child.id);
    collectDescendantIds(child.id, acc);
  });
  return acc;
}

export async function deleteTaskCascade(id) {
  const ids = [id, ...collectDescendantIds(id)];
  ids.forEach((tid) => state.tasks.delete(tid));
  await db.deleteTasks(ids);
  return ids;
}

// Reorder within the same parent level
export async function reorderTask(draggedId, targetId, position /* 'before' | 'after' */) {
  const dragged = state.tasks.get(draggedId);
  const target = state.tasks.get(targetId);
  if (!dragged || !target || dragged.parentId !== target.parentId) return;

  const siblings = getChildren(dragged.parentId).filter((s) => s.id !== draggedId);
  const targetIndex = siblings.findIndex((s) => s.id === targetId);
  const insertAt = position === 'before' ? targetIndex : targetIndex + 1;
  siblings.splice(insertAt, 0, dragged);

  const updates = siblings.map((s, i) => {
    s.order = i;
    return s;
  });
  await db.putTasks(updates);
}

// Indent: make task a child of its immediately preceding sibling
export async function indentTask(id) {
  const task = state.tasks.get(id);
  if (!task) return false;
  const siblings = getChildren(task.parentId);
  const idx = siblings.findIndex((s) => s.id === id);
  if (idx <= 0) return false; // no preceding sibling to nest under

  const newParent = siblings[idx - 1];
  const newSiblings = getChildren(newParent.id);
  const maxOrder = newSiblings.length ? Math.max(...newSiblings.map((s) => s.order)) : -1;

  task.parentId = newParent.id;
  task.order = maxOrder + 1;
  await db.putTask(task);
  return true;
}

// Outdent: move task up to be a sibling of its current parent
export async function outdentTask(id) {
  const task = state.tasks.get(id);
  if (!task || task.parentId === null) return false;

  const parent = state.tasks.get(task.parentId);
  const newParentId = parent.parentId;
  const newSiblings = getChildren(newParentId);
  const maxOrder = newSiblings.length ? Math.max(...newSiblings.map((s) => s.order)) : -1;

  task.parentId = newParentId;
  task.order = maxOrder + 1;
  await db.putTask(task);
  return true;
}

export function addTagToTask(task, tag) {
  tag = tag.trim().toLowerCase();
  if (!tag) return;
  if (!task.tags) task.tags = [];
  if (!task.tags.includes(tag)) task.tags.push(tag);
}
