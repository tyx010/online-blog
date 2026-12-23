<script setup>
import { computed, onMounted, ref } from 'vue'

const session = ref(null)
const account = ref({ username: '', password: '' })
const isAdmin = computed(() => session.value?.role === 'ADMIN')
const categories = ref([])
const categoryId = ref('')
const articles = ref([])
const article = ref(null)
const comments = ref([])
const commentText = ref('')
const categoryName = ref('')
const editingCategoryId = ref(null)
const blankArticle = () => ({ categoryId: '', title: '', content: '' })
const draft = ref(blankArticle())
const editingArticleId = ref(null)
const loading = ref(false)
const error = ref('')
const notice = ref('')

async function request(path, { method = 'GET', body, protectedRequest = false } = {}) {
  const headers = {}
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  if (protectedRequest) headers.Authorization = 'Bearer ' + session.value.token

  const response = await fetch(path, { method, headers, body: JSON.stringify(body) })
  const result = await response.json().catch(() => null)

  if (!response.ok || result?.code !== 0) {
    if (protectedRequest && response.status === 401) logout()
    throw new Error(result?.message || `请求失败（HTTP ${response.status}）`)
  }
  return result.data
}

async function run(action) {
  if (loading.value) return
  loading.value = true
  error.value = ''
  notice.value = ''

  try {
    await action()
  } catch (exception) {
    error.value = exception.message
  } finally {
    loading.value = false
  }
}

function authenticate(action) {
  return run(async () => {
    const data = await request('/api/auth/' + action, {
      method: 'POST', body: account.value
    })
    if (action === 'login') session.value = data
    notice.value = action === 'login' ? '登录成功' : '注册成功，请登录'
    account.value.password = ''
  })
}

function resetArticleEditor() {
  editingArticleId.value = null
  draft.value = blankArticle()
}

function selectCategoryForEdit(category = null) {
  editingCategoryId.value = category?.id ?? null
  categoryName.value = category?.name ?? ''
}

function logout() {
  session.value = null
  commentText.value = ''
  resetArticleEditor()
  selectCategoryForEdit()
}

async function loadCategories() {
  categories.value = await request('/api/categories')
}

async function loadArticles() {
  const path = categoryId.value === ''
    ? '/api/articles'
    : `/api/categories/${categoryId.value}/articles`

  articles.value = await request(path)
}

function changeCategory() {
  return run(async () => {
    article.value = null
    comments.value = []
    commentText.value = ''
    await loadArticles()
  })
}

async function loadComments(id) {
  comments.value = await request(`/api/articles/${id}/comments`)
}

function openArticle(id) {
  return run(async () => {
    article.value = null
    comments.value = []
    commentText.value = ''
    const detail = await request(`/api/articles/${id}`)
    await loadComments(id)
    article.value = detail
  })
}

function postComment() {
  return run(async () => {
    const id = article.value.id
    await request(`/api/articles/${id}/comments`, {
      method: 'POST', body: { content: commentText.value }, protectedRequest: true
    })
    commentText.value = ''
    await loadComments(id)
  })
}

function deleteComment(id) {
  if (!window.confirm('删除这条评论？')) return
  return run(async () => {
    await request(`/api/comments/${id}`, { method: 'DELETE', protectedRequest: true })
    await loadComments(article.value.id)
  })
}

function saveCategory() {
  return run(async () => {
    const id = editingCategoryId.value
    await request('/api/admin/categories' + (id === null ? '' : '/' + id), {
      method: id === null ? 'POST' : 'PUT',
      body: { name: categoryName.value },
      protectedRequest: true
    })
    selectCategoryForEdit()
    await loadCategories()
  })
}

function deleteCategory(category) {
  if (!window.confirm(`删除分类「${category.name}」？`)) return
  return run(async () => {
    await request(`/api/admin/categories/${category.id}`, {
      method: 'DELETE', protectedRequest: true
    })
    if (editingCategoryId.value === category.id) selectCategoryForEdit()
    if (draft.value.categoryId === category.id) draft.value.categoryId = ''
    if (categoryId.value === category.id) {
      categoryId.value = ''
      await loadArticles()
    }
    await loadCategories()
  })
}

function editArticle() {
  const { id, title, content } = article.value
  const summary = articles.value.find(item => item.id === id)
  editingArticleId.value = id
  draft.value = { title, content, categoryId: summary?.categoryId ?? categoryId.value }
  document.getElementById('article-editor').scrollIntoView()
}

function saveArticle() {
  return run(async () => {
    const id = editingArticleId.value
    await request('/api/admin/articles' + (id === null ? '' : '/' + id), {
      method: id === null ? 'POST' : 'PUT',
      body: draft.value,
      protectedRequest: true
    })
    resetArticleEditor()
    await loadArticles()
    if (id !== null && article.value?.id === id) {
      article.value = await request(`/api/articles/${id}`)
    }
    notice.value = id === null ? '文章已发布' : '文章已保存'
  })
}

function deleteArticle() {
  const id = article.value.id
  if (!window.confirm('删除这篇文章及其评论？')) return
  return run(async () => {
    await request(`/api/admin/articles/${id}`, { method: 'DELETE', protectedRequest: true })
    article.value = null
    comments.value = []
    if (editingArticleId.value === id) resetArticleEditor()
    await loadArticles()
  })
}

onMounted(() => run(async () => {
  await loadCategories()
  await loadArticles()
}))
</script>

<template>
  <main>
    <h1>我的博客</h1>
    <p v-if="loading" role="status">加载中…</p>
    <p v-if="notice" role="status">{{ notice }}</p>
    <p v-if="error" role="alert">{{ error }}</p>

    <form v-if="!session" @submit.prevent="authenticate('login')">
      <label>用户名 <input v-model="account.username" autocomplete="username" required></label>
      <label>密码 <input v-model="account.password" type="password" autocomplete="current-password" required></label>
      <button :disabled="loading">登录</button>
      <button type="button" :disabled="loading" @click="authenticate('register')">注册</button>
    </form>
    <p v-else>
      {{ session.username }} · {{ isAdmin ? '管理员' : '普通用户' }}
      <button type="button" :disabled="loading" @click="logout">退出</button>
    </p>

    <h2>文章列表</h2>
    <label>
      分类
      <select v-model="categoryId" :disabled="loading" @change="changeCategory">
        <option value="">全部分类</option>
        <option v-for="category in categories" :key="category.id" :value="category.id">{{ category.name }}</option>
      </select>
    </label>
    <p v-if="!loading && !error && articles.length === 0">这个分类暂无文章。</p>
    <ul>
      <li v-for="item in articles" :key="item.id">
        <button type="button" :disabled="loading" @click="openArticle(item.id)">{{ item.title }}</button>
      </li>
    </ul>

    <article v-if="article">
      <h2>{{ article.title }}</h2>
      <p class="content">{{ article.content }}</p>
      <div v-if="isAdmin">
        <button type="button" :disabled="loading" @click="editArticle">编辑文章</button>
        <button type="button" :disabled="loading" @click="deleteArticle">删除文章</button>
      </div>

      <h3>评论</h3>
      <p v-if="comments.length === 0">还没有评论。</p>
      <ul v-else>
        <li v-for="comment in comments" :key="comment.id">
          {{ comment.content }}
          <button
            v-if="session && (isAdmin || comment.authorId === session.id)"
            type="button" :disabled="loading" @click="deleteComment(comment.id)"
          >删除评论</button>
        </li>
      </ul>
      <form v-if="session" @submit.prevent="postComment">
        <label>评论正文 <textarea v-model="commentText" required maxlength="1000"></textarea></label>
        <button :disabled="loading">发表评论</button>
      </form>
    </article>

    <section v-if="isAdmin">
      <h2>分类管理</h2>
      <form @submit.prevent="saveCategory">
        <label>名称 <input v-model="categoryName" required maxlength="60"></label>
        <button :disabled="loading">{{ editingCategoryId === null ? '新增分类' : '保存分类' }}</button>
        <button v-if="editingCategoryId !== null" type="button" :disabled="loading" @click="selectCategoryForEdit()">取消</button>
      </form>
      <ul>
        <li v-for="category in categories" :key="category.id">
          {{ category.name }}
          <button type="button" :disabled="loading" @click="selectCategoryForEdit(category)">改名</button>
          <button type="button" :disabled="loading" @click="deleteCategory(category)">删除</button>
        </li>
      </ul>

      <h2 id="article-editor">{{ editingArticleId === null ? '发布文章' : '编辑文章' }}</h2>
      <form @submit.prevent="saveArticle">
        <label>标题 <input v-model="draft.title" required maxlength="160"></label>
        <label>分类
          <select v-model="draft.categoryId" required>
            <option value="" disabled>请选择</option>
            <option v-for="category in categories" :key="category.id" :value="category.id">{{ category.name }}</option>
          </select>
        </label>
        <label>正文 <textarea v-model="draft.content" required maxlength="15000" rows="6"></textarea></label>
        <button :disabled="loading">保存文章</button>
        <button v-if="editingArticleId !== null" type="button" :disabled="loading" @click="resetArticleEditor">取消</button>
      </form>
    </section>
  </main>
</template>

<style scoped>
main { max-width: 720px; margin: 2rem auto; padding: 0 1rem; }
form { display: flex; flex-wrap: wrap; gap: 0.6rem; align-items: end; }
form label { display: grid; gap: 0.25rem; }
textarea { width: min(80vw, 30rem); }
li button, select { margin-left: 0.4rem; }
.content { white-space: pre-wrap; overflow-wrap: anywhere; }
[role="alert"] { color: #a32b22; }
</style>
