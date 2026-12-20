const api = require('./api')
const session = require('./session')
const course = require('./course')
const { showError } = require('./request')
const { yuanToFen, fenToYuan, chars, hasContact, imageUrl, labelOf } = require('./format')

const MAX_IMAGES = 9
const MAX_FILE_SIZE = 20 * 1024 * 1024
const ICONS = ['books', 'digital', 'appliance', 'daily', 'sports', 'clothing', 'exam', 'other']

function emptyForm() {
  return { title: '', description: '', priceYuan: '', originalYuan: '', tradeNote: '', aliasesText: '', prompt: '', isbn: '', edition: '' }
}

function emptySlots() {
  return [
    { role: 'COVER', label: '封面' },
    { role: 'SPINE', label: '书脊' },
    { role: 'INNER', label: '内页' },
    { role: 'COPYRIGHT', label: '版权页' }
  ].map((item) => Object.assign({ fileId: '', url: '' }, item))
}

function defaultCategoryIndex(categories) {
  if (course.get() === 'course2') {
    const index = categories.findIndex((item) => course.isBook(item))
    return index >= 0 ? index : 0
  }
  const index = categories.findIndex((item) => !course.isBook(item))
  return index >= 0 ? index : 0
}

function sleep(ms) {
  return new Promise((resolve) => setTimeout(resolve, ms))
}

function blank(value) {
  return !String(value || '').trim()
}

function sameText(left, right) {
  return String(left || '').trim() === String(right || '').trim()
}

function splitAliases(text) {
  return String(text || '').split(/[,，、\n]/).map((part) => part.trim()).filter(Boolean)
}

function iconSrc(icon) {
  const name = ICONS.indexOf(icon) >= 0 ? icon : 'other'
  return '/images/cats/' + name + '.png'
}

const state = {
  verified: false,
  publishBanned: false,
  goodsId: '',
  images: [],
  categories: [],
  categoryNames: [],
  catIndex: 0,
  conditions: [],
  conditionNames: [],
  condIndex: 0,
  meetups: [],
  meetupNames: [],
  meetupIndex: 0,
  form: emptyForm(),
  bookFlow: false,
  textbook: true,
  bookKinds: [],
  bookKindNames: [],
  bookKindIndex: 0,
  bookGrades: [],
  bookGradeNames: [],
  bookGradeIndex: -1,
  bookSlots: emptySlots(),
  assessmentId: '',
  assessmentStatus: '',
  assessmentHint: '',
  assessment: null,
  courseMode: '',
  priceRangeText: '',
  ready: false
}

let editId = ''
let catChosen = false
let draftApplied = null
let legacyBook = false
let photoKey = ''
let courseMode = ''
let booted = false
let picking = false
let uploading = false
let submitting = false
let needsFill = false
let prepareSeq = 0
let rangeSeq = 0
let rangeTimer = null
let openDetailId = ''
let navigating = false
const listeners = new Set()

function resetContent(bookFlow) {
  state.goodsId = ''
  state.images = []
  state.form = emptyForm()
  state.catIndex = 0
  state.condIndex = 0
  state.meetupIndex = 0
  state.bookKindIndex = 0
  state.bookGradeIndex = -1
  state.bookSlots = emptySlots()
  state.assessmentId = ''
  state.assessmentStatus = ''
  state.assessmentHint = ''
  state.assessment = null
  state.priceRangeText = ''
  state.bookFlow = !!bookFlow
  state.textbook = true
}

function view() {
  const coverSlot = state.bookSlots.find((slot) => slot.role === 'COVER')
  const coverUrl = state.bookFlow ? (coverSlot && coverSlot.url) || '' : (state.images[0] && state.images[0].url) || ''
  let actionText = '发布'
  if (state.goodsId) actionText = '保存'
  else if (state.bookFlow) actionText = state.assessmentStatus === 'DONE' ? '按该成色发布' : '评估成色'
  return {
    verified: state.verified,
    publishBanned: state.publishBanned,
    goodsId: state.goodsId,
    images: state.images.slice(),
    categories: state.categories,
    categoryNames: state.categoryNames,
    catIndex: state.catIndex,
    conditions: state.conditions,
    conditionNames: state.conditionNames,
    condIndex: state.condIndex,
    meetups: state.meetups,
    meetupNames: state.meetupNames,
    meetupIndex: state.meetupIndex,
    form: Object.assign({}, state.form),
    bookFlow: state.bookFlow,
    textbook: state.textbook,
    bookKinds: state.bookKinds,
    bookKindNames: state.bookKindNames,
    bookKindIndex: state.bookKindIndex,
    bookGrades: state.bookGrades,
    bookGradeNames: state.bookGradeNames,
    bookGradeIndex: state.bookGradeIndex,
    bookSlots: state.bookSlots.map((slot) => Object.assign({}, slot)),
    assessmentId: state.assessmentId,
    assessmentStatus: state.assessmentStatus,
    assessmentHint: state.assessmentHint,
    assessment: state.assessment,
    courseMode: state.courseMode,
    priceRangeText: state.priceRangeText,
    ready: state.ready,
    showCategory: state.categories.length > 1,
    coverUrl: coverUrl,
    actionText: actionText,
    canPublish: state.verified && (!state.publishBanned || !!state.goodsId)
  }
}

function emit() {
  const data = view()
  listeners.forEach((fn) => fn(data))
}

function subscribe(fn) {
  listeners.add(fn)
  fn(view())
  return function unsubscribe() {
    listeners.delete(fn)
  }
}

function isPicking() {
  return picking
}

function takePublished() {
  const id = openDetailId
  openDetailId = ''
  return id
}

function boot() {
  const mode = course.get()
  const switched = courseMode && courseMode !== mode
  courseMode = mode
  booted = true
  if (switched) {
    editId = ''
    catChosen = false
    draftApplied = null
    legacyBook = false
    photoKey = ''
    needsFill = false
    resetContent(mode === 'course2')
  }
  const incoming = session.takeEditGoods()
  if (incoming && incoming !== editId) {
    editId = incoming
    draftApplied = null
    legacyBook = false
    photoKey = ''
    needsFill = true
    state.images = []
    state.form = emptyForm()
    state.catIndex = 0
    state.condIndex = 0
    state.meetupIndex = 0
    state.bookGradeIndex = -1
    state.assessmentId = ''
    state.assessmentStatus = ''
    state.assessmentHint = ''
    state.assessment = null
    state.priceRangeText = ''
  }
  state.goodsId = editId || ''
  state.courseMode = mode
  const user = session.user()
  state.verified = !!(user && user.verifyStatus === 'VERIFIED')
  state.publishBanned = !!(user && user.publishBanned)
  emit()
  if (!state.verified || (state.publishBanned && !editId)) return
  prepare()
}

function prepare() {
  const seq = (prepareSeq += 1)
  Promise.all([api.ensureMeta(), api.categories(), api.buildings({ meetupOnly: true })])
    .then(([meta, cats, buildings]) => {
      if (seq !== prepareSeq) return
      const allCategories = Array.isArray(cats) ? cats : (cats && cats.list) || []
      const categories = allCategories.filter((item) => course.allows(item)).map((item) => {
        return Object.assign({}, item, { iconSrc: iconSrc(item.icon) })
      })
      const meetups = Array.isArray(buildings) ? buildings : (buildings && buildings.list) || []
      const conditions = (meta.enums && meta.enums.goodsCondition) || []
      const bookKinds = (meta.enums && meta.enums.bookKind) || []
      const bookGrades = (meta.enums && meta.enums.bookGrade) || []
      let catIndex = state.catIndex
      if (!editId && !catChosen) catIndex = defaultCategoryIndex(categories)
      if (catIndex < 0 || catIndex >= categories.length) catIndex = 0
      const category = categories[catIndex]
      const kind = bookKinds[state.bookKindIndex]
      state.categories = categories
      state.categoryNames = categories.map((item) => item.name)
      state.catIndex = catIndex
      state.meetups = meetups
      state.meetupNames = meetups.map((item) => item.name)
      state.conditions = conditions
      state.conditionNames = conditions.map((item) => item.label)
      state.bookKinds = bookKinds
      state.bookKindNames = bookKinds.map((item) => item.label)
      state.bookGrades = bookGrades
      state.bookGradeNames = bookGrades.map((item) => item.value + ' · ' + item.label)
      state.bookFlow = !editId && course.isBook(category)
      state.textbook = !kind || kind.value === 'TEXTBOOK'
      state.courseMode = course.get()
      state.ready = true
      if (!state.bookSlots.length) state.bookSlots = emptySlots()
      emit()
      if (needsFill && editId) {
        needsFill = false
        fill(editId)
      }
    })
    .catch((err) => {
      if (seq === prepareSeq) showError(err)
    })
}

function fill(id) {
  api.goodsDetail(id).then((goods) => {
    if (editId !== id) return
    if (!course.allows(goods)) {
      editId = ''
      state.goodsId = ''
      emit()
      wx.showToast({ title: course.name('course2') + '只能改纸质书', icon: 'none' })
      return
    }
    const images = (goods.images || []).map((img) => ({
      fileId: img.fileId || img.id,
      url: imageUrl(img)
    }))
    const catIndex = Math.max(0, state.categories.findIndex((item) => item.id === (goods.category && goods.category.id)))
    const condIndex = Math.max(0, state.conditions.findIndex((item) => item.value === goods.condition))
    const meetupIndex = Math.max(0, state.meetups.findIndex((item) => item.id === (goods.meetupBuilding && goods.meetupBuilding.id)))
    state.images = images
    state.catIndex = catIndex
    state.condIndex = condIndex
    state.meetupIndex = meetupIndex
    state.form = {
      title: goods.title || '',
      description: goods.description || '',
      priceYuan: fenToYuan(goods.price),
      originalYuan: goods.originalPrice ? fenToYuan(goods.originalPrice) : '',
      tradeNote: goods.tradeNote || '',
      aliasesText: Array.isArray(goods.aliases) ? goods.aliases.join('，') : '',
      prompt: '',
      isbn: '',
      edition: ''
    }
    legacyBook = !!(goods.category && (goods.category.book || goods.category.icon === 'books'))
    catChosen = true
    emit()
  }).catch(showError)
}

function guard() {
  if (!course.ensure()) return false
  if (!booted || !state.ready) {
    wx.navigateBack({
      fail: () => wx.switchTab({ url: '/pages/publish/publish' })
    })
    return false
  }
  return true
}

function setField(key, value) {
  state.form[key] = value
  emit()
  if (state.bookFlow && key === 'title') scheduleRange()
}

function chooseCategory(index) {
  const category = state.categories[index]
  if (!category) return
  if (editId && course.isBook(category) && !legacyBook) {
    wx.showToast({ title: '不能改成教材书籍，请新发布', icon: 'none' })
    return
  }
  catChosen = true
  state.catIndex = index
  state.bookFlow = !editId && course.isBook(category)
  if (!state.bookFlow) {
    clearAssessment()
    return
  }
  emit()
}

function chooseBookKind(index) {
  const kind = state.bookKinds[index]
  state.bookKindIndex = index
  state.textbook = !kind || kind.value === 'TEXTBOOK'
  clearAssessment()
}

function chooseBookGrade(index) {
  state.bookGradeIndex = index
  emit()
  scheduleRange()
}

function chooseCondition(index) {
  state.condIndex = index
  emit()
}

function chooseMeetup(index) {
  state.meetupIndex = index
  emit()
}

function clearAssessment() {
  photoKey = ''
  if (rangeTimer) clearTimeout(rangeTimer)
  state.assessmentId = ''
  state.assessmentStatus = ''
  state.assessmentHint = ''
  state.assessment = null
  state.bookGradeIndex = -1
  state.priceRangeText = ''
  emit()
}

function scheduleRange() {
  if (rangeTimer) clearTimeout(rangeTimer)
  rangeTimer = setTimeout(loadPriceRange, 400)
}

function loadPriceRange() {
  if (!state.bookFlow || state.assessmentStatus !== 'DONE') {
    if (state.priceRangeText) {
      state.priceRangeText = ''
      emit()
    }
    return
  }
  const grade = state.bookGrades[state.bookGradeIndex]
  const title = (state.form.title || '').trim()
  if (!grade || chars(title) < 2) {
    state.priceRangeText = ''
    emit()
    return
  }
  const seq = (rangeSeq += 1)
  api.bookPriceRange({ title, grade: grade.value }).then((data) => {
    if (seq !== rangeSeq || !data) return
    const sample = Number(data.sampleCount) >= 3 ? '，取自同名同档的在售和已售标价' : ''
    state.priceRangeText = '参考区间 ¥' + fenToYuan(data.priceFloor) + '–¥' + fenToYuan(data.priceCeiling) + sample + '。' + (data.disclaimer || '仅供参考，不改标价')
    emit()
  }).catch(() => {
    if (seq === rangeSeq) {
      state.priceRangeText = ''
      emit()
    }
  })
}

function generate() {
  if (!state.images.length) return wx.showToast({ title: '请先上传图片', icon: 'none' })
  const prompt = (state.form.prompt || '').trim()
  if (prompt && (chars(prompt) > 200 || hasContact(prompt))) {
    return wx.showToast({ title: '补充说明 200 字以内，且不能含联系方式', icon: 'none' })
  }
  const body = { imageFileIds: state.images.map((item) => item.fileId) }
  if (prompt) body.prompt = prompt
  wx.showLoading({ title: '生成草稿' })
  api.goodsDraft(body).then((draft) => {
    wx.hideLoading()
    if (!draft || !draft.filled) {
      wx.showToast({ title: '没有生成草稿，请继续手填', icon: 'none' })
      return
    }
    const prev = draftApplied || {}
    const form = Object.assign({}, state.form)
    const applied = {
      title: prev.title,
      description: prev.description,
      tradeNote: prev.tradeNote,
      priceYuan: prev.priceYuan,
      catIndex: prev.catIndex,
      condIndex: prev.condIndex
    }
    const fillText = (key, incoming) => {
      if (blank(incoming)) return
      if (blank(form[key]) || sameText(form[key], prev[key])) {
        form[key] = String(incoming).trim()
        applied[key] = form[key]
      }
    }
    fillText('title', draft.title)
    fillText('description', draft.description)
    fillText('tradeNote', draft.tradeNote)
    if (draft.suggestedPrice != null) fillText('priceYuan', fenToYuan(draft.suggestedPrice))
    const first = !draftApplied
    const textWasEmpty = blank(state.form.title) && blank(state.form.description)
    const fillIndex = (key, index) => {
      if (index < 0) return
      const canReplace = first ? textWasEmpty : state[key] === prev[key]
      if (!canReplace) return
      state[key] = index
      applied[key] = index
    }
    if (draft.categoryId) {
      fillIndex('catIndex', state.categories.findIndex((item) => item.id === draft.categoryId))
    }
    if (draft.condition) {
      fillIndex('condIndex', state.conditions.findIndex((item) => item.value === draft.condition))
    }
    state.form = form
    const category = state.categories[state.catIndex]
    state.bookFlow = !editId && course.isBook(category)
    if (applied.catIndex != null) catChosen = true
    draftApplied = applied
    if (!state.bookFlow) clearAssessment()
    else emit()
    wx.showToast({ title: '草稿已填入，下一步可改', icon: 'none' })
  }).catch((err) => {
    wx.hideLoading()
    showError(err)
  })
}

function chooseSlot(role) {
  if (uploading) return
  picking = true
  wx.chooseMedia({
    count: 1,
    mediaType: ['image'],
    sizeType: ['compressed'],
    success: (res) => {
      const file = (res.tempFiles || [])[0]
      if (!file) return
      if (file.size > MAX_FILE_SIZE) {
        wx.showToast({ title: '图片超过 20MB', icon: 'none' })
        return
      }
      uploading = true
      wx.showLoading({ title: '上传中', mask: true })
      api.upload(file.tempFilePath, 'GOODS').then((data) => {
        state.bookSlots = state.bookSlots.map((slot) => {
          if (slot.role !== role) return slot
          return Object.assign({}, slot, { fileId: data.fileId, url: data.url || file.tempFilePath })
        })
        clearAssessment()
      }).catch(showError).finally(() => {
        wx.hideLoading()
        uploading = false
      })
    },
    complete: () => {
      picking = false
    }
  })
}

function clearSlot(role) {
  state.bookSlots = state.bookSlots.map((slot) => {
    if (slot.role !== role) return slot
    return Object.assign({}, slot, { fileId: '', url: '' })
  })
  clearAssessment()
}

function chooseImages() {
  if (uploading) return
  const left = MAX_IMAGES - state.images.length
  if (left <= 0) return wx.showToast({ title: '最多 ' + MAX_IMAGES + ' 张', icon: 'none' })
  picking = true
  wx.chooseMedia({
    count: left,
    mediaType: ['image'],
    sizeType: ['compressed'],
    success: (res) => {
      const files = res.tempFiles || []
      if (!files.length) return
      uploading = true
      const stop = (index, reason) => {
        wx.hideLoading()
        uploading = false
        wx.showToast({ title: '第 ' + (index + 1) + ' 张' + reason, icon: 'none' })
      }
      const run = (index) => {
        if (index >= files.length || state.images.length >= MAX_IMAGES) {
          wx.hideLoading()
          uploading = false
          return
        }
        const file = files[index]
        if (file.size > MAX_FILE_SIZE) {
          stop(index, '超过 20MB，已保留前面的图片')
          return
        }
        wx.showLoading({ title: '上传 ' + (index + 1) + '/' + files.length, mask: true })
        api.upload(file.tempFilePath, 'GOODS').then((data) => {
          state.images = state.images.concat([{ fileId: data.fileId, url: data.url || file.tempFilePath }])
          emit()
          run(index + 1)
        }).catch((err) => {
          stop(index, '上传失败：' + ((err && err.message) || '请重试'))
        })
      }
      run(0)
    },
    complete: () => {
      picking = false
    }
  })
}

function removeImage(index) {
  const images = state.images.slice()
  images.splice(index, 1)
  state.images = images
  emit()
}

function photosError() {
  if (!state.ready) return '正在加载'
  if (state.bookFlow) {
    const missing = state.bookSlots.find((slot) => {
      if (slot.role === 'COPYRIGHT' && !state.textbook) return false
      return !slot.fileId
    })
    if (!missing) return ''
    return '请上传' + (missing.role === 'COPYRIGHT' ? '版权页' : missing.label)
  }
  if (!state.images.length) return '至少 1 张图片'
  return ''
}

function infoError() {
  const form = state.form
  const title = (form.title || '').trim()
  const description = (form.description || '').trim()
  const edition = (form.edition || '').trim()
  const isbn = (form.isbn || '').trim()
  if (chars(title) < 2 || chars(title) > 30) return '标题 2–30 字'
  if (chars(description) < 1 || chars(description) > 500) return '描述 1–500 字'
  if (state.bookFlow && chars(edition) > 40) return '版本最多 40 字'
  if (hasContact(title + description + edition + isbn)) return '不能填写联系方式'
  const price = yuanToFen(form.priceYuan)
  if (price == null || price < 1 || price > 9999900) return '标价需在 0.01–99999 元'
  if ((form.originalYuan || '').trim()) {
    const originalPrice = yuanToFen(form.originalYuan)
    if (originalPrice == null || originalPrice < 1) return '原价格式不对'
  }
  if (state.bookFlow) {
    if (isbn && !/^\d{10}$|^\d{13}$/.test(isbn.replace(/[-\s]/g, ''))) return 'ISBN 为 10 或 13 位数字'
    if (!state.bookKinds[state.bookKindIndex]) return '请选择书类'
  } else if (!state.conditions[state.condIndex]) {
    return '请选择成色'
  }
  return ''
}

function meetError() {
  const tradeNote = (state.form.tradeNote || '').trim()
  if (chars(tradeNote) > 100) return '交易说明最多 100 字'
  const aliasParts = splitAliases(state.form.aliasesText)
  if (aliasParts.length > 5) return '同义叫法最多 5 条'
  if (aliasParts.some((part) => chars(part) > 20 || hasContact(part))) {
    return '每条同义叫法 1–20 字，且不能含联系方式'
  }
  if (hasContact(tradeNote)) return '不能填写联系方式'
  if (!state.meetups[state.meetupIndex]) return '请选择面交点'
  return ''
}

function toast(message) {
  if (message) wx.showToast({ title: message, icon: 'none' })
  return !!message
}

function openStep(url) {
  if (navigating) return
  navigating = true
  wx.navigateTo({
    url: url,
    complete: () => {
      navigating = false
    }
  })
}

function goInfo() {
  if (toast(photosError())) return
  openStep('/pages/publish-info/publish-info')
}

function goMeet() {
  if (toast(infoError())) return
  openStep('/pages/publish-meet/publish-meet')
}

function priceFields() {
  const price = yuanToFen(state.form.priceYuan)
  let originalPrice
  if ((state.form.originalYuan || '').trim()) originalPrice = yuanToFen(state.form.originalYuan)
  else if (editId) originalPrice = null
  return { price, originalPrice }
}

function finish(id, saved) {
  wx.showToast({ title: saved ? '已保存' : '已发布', icon: 'success' })
  setTimeout(() => {
    openDetailId = id
    editId = ''
    catChosen = false
    draftApplied = null
    legacyBook = false
    photoKey = ''
    needsFill = false
    resetContent(course.get() === 'course2')
    emit()
    wx.navigateBack({
      delta: 2,
      fail: () => {
        openDetailId = ''
        wx.navigateTo({ url: '/pages/detail/detail?id=' + id })
      }
    })
  }, 400)
}

function submit() {
  if (state.bookFlow) {
    submitBook()
    return
  }
  if (toast(infoError()) || toast(meetError()) || toast(photosError())) return
  const form = state.form
  const title = (form.title || '').trim()
  const description = (form.description || '').trim()
  const tradeNote = (form.tradeNote || '').trim()
  const aliasParts = splitAliases(form.aliasesText)
  const prices = priceFields()
  const category = state.categories[state.catIndex]
  const condition = state.conditions[state.condIndex]
  const meetup = state.meetups[state.meetupIndex]
  if (!category || !condition || !meetup) {
    wx.showToast({ title: '请选择分类、成色和面交点', icon: 'none' })
    return
  }
  const body = {
    title,
    description,
    categoryId: category.id,
    condition: condition.value,
    price: prices.price,
    imageFileIds: state.images.map((item) => item.fileId),
    meetupBuildingId: meetup.id,
    aliases: aliasParts,
    tradeNote: tradeNote || null
  }
  if (prices.originalPrice !== undefined) body.originalPrice = prices.originalPrice
  const req = editId ? api.updateGoods(editId, body) : api.createGoods(body)
  const savedId = editId
  req.then((goods) => {
    finish((goods && goods.id) || savedId, !!savedId)
  }).catch(showError)
}

function bookPayload() {
  if (toast(infoError()) || toast(meetError())) return null
  const form = state.form
  const prices = priceFields()
  const kind = state.bookKinds[state.bookKindIndex]
  const meetup = state.meetups[state.meetupIndex]
  return {
    title: (form.title || '').trim(),
    description: (form.description || '').trim(),
    tradeNote: (form.tradeNote || '').trim(),
    edition: (form.edition || '').trim(),
    isbn: (form.isbn || '').trim(),
    aliasParts: splitAliases(form.aliasesText),
    price: prices.price,
    originalPrice: prices.originalPrice == null ? null : prices.originalPrice,
    bookKind: kind.value,
    meetup
  }
}

function currentPhotoKey(bookKind) {
  return bookKind + '|' + state.bookSlots.map((slot) => slot.role + ':' + slot.fileId).join(',')
}

function assessmentSummary(row) {
  if (row.lowConfidence || !row.grade) {
    return { title: '暂无法判断成色', reason: row.hint || '请补拍或自行选择成色。' }
  }
  const marks = []
  for (const defect of row.defects || []) {
    const photo = (row.photos || []).find((item) => item.fileId === defect.fileId)
    const role = photo ? labelOf('bookPhotoRole', photo.role) : ''
    const mark = role + labelOf('bookDefect', defect.type)
    if (!marks.includes(mark)) marks.push(mark)
  }
  const fallback = marks.length ? '多种瑕疵同时出现时，按较差的一档评定。'
    : row.grade === 'A' ? '上传的照片中未检出明显瑕疵，请核对实物。' : '未返回具体瑕疵位置，请对照照片核实档位。'
  return {
    title: 'AI 评估 · ' + row.grade + ' 档',
    reason: row.hint || fallback,
    marks: marks.join('、'),
    cap: row.gradeCapped ? row.capReason : ''
  }
}

function submitBook() {
  if (submitting) return
  const fields = bookPayload()
  if (!fields) return
  if (toast(photosError())) return
  const key = currentPhotoKey(fields.bookKind)
  if (state.assessmentId && state.assessmentStatus === 'DONE' && photoKey === key) {
    publishAssessed(fields)
    return
  }
  submitting = true
  wx.showLoading({ title: '正在评估成色', mask: true })
  const photos = state.bookSlots.filter((slot) => slot.fileId).map((slot) => ({ fileId: slot.fileId, role: slot.role }))
  api.createBookAssessment({ bookKind: fields.bookKind, title: fields.title, photos }).then((created) => {
    return pollAssessment(created.assessmentId)
  }).then((row) => {
    wx.hideLoading()
    submitting = false
    if (!row || row.status === 'QUEUED' || row.status === 'RUNNING') {
      state.assessmentHint = '评估还在进行，请稍后再试'
      emit()
      return
    }
    if (row.status !== 'DONE') {
      photoKey = ''
      state.assessmentId = ''
      state.assessmentStatus = row.status || ''
      state.assessmentHint = row.hint || (row.status === 'NEED_RETAKE' ? '请按提示重拍' : '识别失败，请再试一次')
      state.bookGradeIndex = -1
      emit()
      return
    }
    const gradeIndex = state.bookGrades.findIndex((item) => item.value === row.grade)
    photoKey = key
    state.assessmentId = row.assessmentId
    state.assessmentStatus = 'DONE'
    state.assessment = assessmentSummary(row)
    state.assessmentHint = row.disclaimer || '识别结果供卖家确认，不代表平台保证成色'
    state.bookGradeIndex = gradeIndex
    emit()
    scheduleRange()
    wx.showToast({ title: gradeIndex < 0 ? '请自己选择成色后再发布' : '请确认成色后发布', icon: 'none' })
  }).catch((err) => {
    wx.hideLoading()
    submitting = false
    showError(err)
  })
}

function publishAssessed(fields) {
  const grade = state.bookGrades[state.bookGradeIndex]
  if (!grade) {
    wx.showToast({ title: '请选择成色', icon: 'none' })
    return
  }
  submitting = true
  wx.showLoading({ title: '发布中', mask: true })
  api.publishBook({
    assessmentId: state.assessmentId,
    title: fields.title,
    description: fields.description,
    bookKind: fields.bookKind,
    edition: fields.edition || null,
    isbn: fields.isbn || null,
    grade: grade.value,
    price: fields.price,
    originalPrice: fields.originalPrice,
    meetupBuildingId: fields.meetup.id,
    aliases: fields.aliasParts,
    tradeNote: fields.tradeNote || null
  }).then((goods) => {
    wx.hideLoading()
    submitting = false
    finish(goods.id, false)
  }).catch((err) => {
    wx.hideLoading()
    submitting = false
    showError(err)
  })
}

function pollAssessment(id, left) {
  const remain = left == null ? 20 : left
  return api.bookAssessment(id).then((row) => {
    if (!row || (row.status !== 'QUEUED' && row.status !== 'RUNNING') || remain <= 0) return row
    return sleep(1000).then(() => pollAssessment(id, remain - 1))
  })
}

module.exports = {
  view,
  subscribe,
  isPicking,
  takePublished,
  boot,
  guard,
  setField,
  chooseCategory,
  chooseBookKind,
  chooseBookGrade,
  chooseCondition,
  chooseMeetup,
  generate,
  chooseSlot,
  clearSlot,
  chooseImages,
  removeImage,
  goInfo,
  goMeet,
  submit
}
