const api = require('../../utils/api')
const session = require('../../utils/session')
const course = require('../../utils/course')
const { showError } = require('../../utils/request')
const { yuanToFen, fenToYuan, chars, hasContact, imageUrl } = require('../../utils/format')

const MAX_IMAGES = 9
const MAX_FILE_SIZE = 20 * 1024 * 1024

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

function sleep(ms) {
  return new Promise((resolve) => setTimeout(resolve, ms))
}

function blank(value) {
  return !String(value || '').trim()
}

function sameText(left, right) {
  return String(left || '').trim() === String(right || '').trim()
}

Page({
  data: {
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
    courseMode: '',
    priceRangeText: ''
  },
  onLoad() {},
  onHide() {
    if (this._picking) this._pickerHid = true
  },
  onShow() {
    if (!course.ensure()) return
    const mode = course.get()
    const switched = this._course && this._course !== mode
    this._course = mode
    this.setData({ courseMode: mode })
    if (switched) {
      this.editId = ''
      this._catChosen = false
      this._draftApplied = null
      this.setData({ goodsId: '', catIndex: 0, images: [], form: emptyForm(), bookFlow: mode === 'course2' })
    }
    // 选图会让页面 onHide/onShow 一次，这不是重新进入发布页
    if (this._pickerHid) {
      this._pickerHid = false
      return
    }
    const editId = session.takeEditGoods()
    if (editId || this.editId) {
      this._draftApplied = null
      this.setData({ images: [], catIndex: 0, condIndex: 0, meetupIndex: 0, form: emptyForm() })
    }
    this.editId = editId
    this.setData({ goodsId: editId })
    const user = session.user()
    const verified = !!(user && user.verifyStatus === 'VERIFIED')
    const publishBanned = !!(user && user.publishBanned)
    this.setData({ verified, publishBanned })
    if (!verified || (publishBanned && !editId)) return
    this.prepare()
  },
  prepare() {
    Promise.all([api.ensureMeta(), api.categories(), api.buildings({ meetupOnly: true })])
      .then(([meta, cats, buildings]) => {
        const allCategories = Array.isArray(cats) ? cats : (cats && cats.list) || []
        const categories = allCategories.filter((item) => course.allows(item))
        const meetups = Array.isArray(buildings) ? buildings : (buildings && buildings.list) || []
        const conditions = (meta.enums && meta.enums.goodsCondition) || []
        const bookKinds = (meta.enums && meta.enums.bookKind) || []
        const bookGrades = (meta.enums && meta.enums.bookGrade) || []
        let catIndex = this.data.catIndex
        if (!this.editId && !this._catChosen) catIndex = 0
        const category = categories[catIndex]
        this.setData({
          categories,
          categoryNames: categories.map((c) => c.name),
          catIndex,
          meetups,
          meetupNames: meetups.map((b) => b.name),
          conditions,
          conditionNames: conditions.map((c) => c.label),
          bookKinds,
          bookKindNames: bookKinds.map((c) => c.label),
          bookGrades,
          bookGradeNames: bookGrades.map((c) => c.label),
          bookFlow: !this.editId && !!(category && category.book),
          textbook: !(bookKinds[this.data.bookKindIndex] && bookKinds[this.data.bookKindIndex].value !== 'TEXTBOOK'),
          bookSlots: this.data.bookSlots.length ? this.data.bookSlots : emptySlots()
        })
        if (this.editId) this.fill(this.editId)
      })
      .catch(showError)
  },
  fill(id) {
    api.goodsDetail(id).then((g) => {
      if (!course.allows(g)) {
        this.editId = ''
        this.setData({ goodsId: '' })
        wx.showToast({ title: course.name('course2') + '只能改纸质书', icon: 'none' })
        return
      }
      const images = (g.images || []).map((img) => ({
        fileId: img.fileId || img.id,
        url: imageUrl(img)
      }))
      const catIndex = Math.max(0, this.data.categories.findIndex((c) => c.id === (g.category && g.category.id)))
      const condIndex = Math.max(0, this.data.conditions.findIndex((c) => c.value === g.condition))
      const meetupIndex = Math.max(
        0,
        this.data.meetups.findIndex((b) => b.id === (g.meetupBuilding && g.meetupBuilding.id))
      )
      this.setData({
        images,
        catIndex,
        condIndex,
        meetupIndex,
        form: {
          title: g.title || '',
          description: g.description || '',
          priceYuan: fenToYuan(g.price),
          originalYuan: g.originalPrice ? fenToYuan(g.originalPrice) : '',
          tradeNote: g.tradeNote || '',
          aliasesText: Array.isArray(g.aliases) ? g.aliases.join('，') : '',
          prompt: '',
          isbn: '',
          edition: ''
        }
      })
      this.legacyBook = !!(g.category && g.category.book)
    }).catch(showError)
  },
  syncTextbook(index) {
    const kind = this.data.bookKinds[index]
    this.setData({ textbook: !kind || kind.value === 'TEXTBOOK', bookKindIndex: index })
  },
  onCat(e) {
    const catIndex = Number(e.detail.value)
    const category = this.data.categories[catIndex]
    if (this.editId && category && category.book && !this.legacyBook) {
      wx.showToast({ title: '不能改成教材书籍，请新发布', icon: 'none' })
      return
    }
    this._catChosen = true
    const bookFlow = !this.editId && !!(category && category.book)
    this.setData({ catIndex, bookFlow })
    if (!bookFlow) this.clearAssessment()
  },
  onBookKind(e) {
    this.syncTextbook(Number(e.detail.value))
    this.clearAssessment()
  },
  onBookGrade(e) {
    this.setData({ bookGradeIndex: Number(e.detail.value) }, () => this.scheduleRange())
  },
  clearAssessment() {
    this._photoKey = ''
    if (this._rangeTimer) clearTimeout(this._rangeTimer)
    this.setData({ assessmentId: '', assessmentStatus: '', assessmentHint: '', bookGradeIndex: -1, priceRangeText: '' })
  },
  setF(e) {
    this.setData({ ['form.' + e.currentTarget.dataset.k]: e.detail.value })
    if (this.data.bookFlow && e.currentTarget.dataset.k === 'title') this.scheduleRange()
  },
  scheduleRange() {
    if (this._rangeTimer) clearTimeout(this._rangeTimer)
    this._rangeTimer = setTimeout(() => this.loadPriceRange(), 400)
  },
  loadPriceRange() {
    if (!this.data.bookFlow || this.data.assessmentStatus !== 'DONE') {
      if (this.data.priceRangeText) this.setData({ priceRangeText: '' })
      return
    }
    const grade = this.data.bookGrades[this.data.bookGradeIndex]
    const title = ((this.data.form && this.data.form.title) || '').trim()
    if (!grade || chars(title) < 2) {
      this.setData({ priceRangeText: '' })
      return
    }
    const seq = (this._rangeSeq = (this._rangeSeq || 0) + 1)
    api.bookPriceRange({ title, grade: grade.value }).then((data) => {
      if (seq !== this._rangeSeq || !data) return
      const sample = Number(data.sampleCount) >= 3 ? '，取自同名同档的在售和已售标价' : ''
      this.setData({
        priceRangeText: '参考区间 ¥' + fenToYuan(data.priceFloor) + '–¥' + fenToYuan(data.priceCeiling) + sample + '。' + (data.disclaimer || '仅供参考，不改标价')
      })
    }).catch(() => {
      if (seq === this._rangeSeq) this.setData({ priceRangeText: '' })
    })
  },
  onCond(e) { this.setData({ condIndex: Number(e.detail.value) }) },
  onMeetup(e) { this.setData({ meetupIndex: Number(e.detail.value) }) },
  goVerify() { wx.navigateTo({ url: '/pages/verify/verify' }) },
  draft() {
    if (!this.data.images.length) return wx.showToast({ title: '请先上传图片', icon: 'none' })
    const prompt = (this.data.form.prompt || '').trim()
    if (prompt && (chars(prompt) > 200 || hasContact(prompt))) {
      return wx.showToast({ title: '补充说明 200 字以内，且不能含联系方式', icon: 'none' })
    }
    const body = { imageFileIds: this.data.images.map((x) => x.fileId) }
    if (prompt) body.prompt = prompt
    wx.showLoading({ title: '生成草稿' })
    api
      .goodsDraft(body)
      .then((draft) => {
        wx.hideLoading()
        if (!draft || !draft.filled) {
          wx.showToast({ title: '没有生成草稿，请继续手填', icon: 'none' })
          return
        }
        const prev = this._draftApplied || {}
        const form = Object.assign({}, this.data.form)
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
        const next = { form }
        const first = !this._draftApplied
        const textWasEmpty = blank(this.data.form.title) && blank(this.data.form.description)
        const fillIndex = (key, index) => {
          if (index < 0) return
          const canReplace = first ? textWasEmpty : this.data[key] === prev[key]
          if (!canReplace) return
          next[key] = index
          applied[key] = index
        }
        if (draft.categoryId) {
          fillIndex('catIndex', this.data.categories.findIndex((item) => item.id === draft.categoryId))
        }
        if (draft.condition) {
          fillIndex('condIndex', this.data.conditions.findIndex((item) => item.value === draft.condition))
        }
        this._draftApplied = applied
        this.setData(next)
        wx.showToast({ title: '草稿已填入，请确认后发布', icon: 'none' })
      })
      .catch((err) => {
        wx.hideLoading()
        showError(err)
      })
  },
  chooseSlot(e) {
    if (this._uploading) return
    const role = e.currentTarget.dataset.role
    this._picking = true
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
        this._uploading = true
        wx.showLoading({ title: '上传中', mask: true })
        api.upload(file.tempFilePath, 'GOODS').then((data) => {
          const bookSlots = this.data.bookSlots.map((slot) => {
            if (slot.role !== role) return slot
            return Object.assign({}, slot, { fileId: data.fileId, url: data.url || file.tempFilePath })
          })
          this.setData({ bookSlots })
          this.clearAssessment()
        }).catch(showError).finally(() => {
          wx.hideLoading()
          this._uploading = false
        })
      },
      complete: () => {
        this._picking = false
      }
    })
  },
  clearSlot(e) {
    const role = e.currentTarget.dataset.role
    const bookSlots = this.data.bookSlots.map((slot) => {
      if (slot.role !== role) return slot
      return Object.assign({}, slot, { fileId: '', url: '' })
    })
    this.setData({ bookSlots })
    this.clearAssessment()
  },
  choose() {
    if (this._uploading) return
    const left = MAX_IMAGES - this.data.images.length
    if (left <= 0) return wx.showToast({ title: '最多 ' + MAX_IMAGES + ' 张', icon: 'none' })
    this._picking = true
    wx.chooseMedia({
      count: left,
      mediaType: ['image'],
      sizeType: ['compressed'],
      success: (res) => {
        const files = res.tempFiles || []
        if (!files.length) return
        this._uploading = true
        const stop = (i, reason) => {
          wx.hideLoading()
          this._uploading = false
          wx.showToast({ title: '第 ' + (i + 1) + ' 张' + reason, icon: 'none' })
        }
        const run = (i) => {
          if (i >= files.length || this.data.images.length >= MAX_IMAGES) {
            wx.hideLoading()
            this._uploading = false
            return
          }
          const f = files[i]
          if (f.size > MAX_FILE_SIZE) {
            stop(i, '超过 20MB，已保留前面的图片')
            return
          }
          wx.showLoading({ title: '上传 ' + (i + 1) + '/' + files.length, mask: true })
          api
            .upload(f.tempFilePath, 'GOODS')
            .then((data) => {
              this.setData({ images: this.data.images.concat([{ fileId: data.fileId, url: data.url || f.tempFilePath }]) })
              run(i + 1)
            })
            .catch((err) => {
              stop(i, '上传失败：' + ((err && err.message) || '请重试'))
            })
        }
        run(0)
      },
      complete: () => {
        this._picking = false
      }
    })
  },
  delImg(e) {
    const images = this.data.images.slice()
    images.splice(e.currentTarget.dataset.i, 1)
    this.setData({ images })
  },
  submit() {
    if (this.data.bookFlow) {
      this.submitBook()
      return
    }
    const form = this.data.form
    const title = (form.title || '').trim()
    const description = (form.description || '').trim()
    const tradeNote = (form.tradeNote || '').trim()
    if (chars(title) < 2 || chars(title) > 30) return wx.showToast({ title: '标题 2–30 字', icon: 'none' })
    if (chars(description) < 1 || chars(description) > 500) return wx.showToast({ title: '描述 1–500 字', icon: 'none' })
    if (chars(tradeNote) > 100) return wx.showToast({ title: '交易说明最多 100 字', icon: 'none' })
    const aliasParts = (form.aliasesText || '').split(/[,，、\n]/).map((s) => s.trim()).filter(Boolean)
    if (aliasParts.length > 5) return wx.showToast({ title: '同义叫法最多 5 条', icon: 'none' })
    if (aliasParts.some((part) => chars(part) > 20 || hasContact(part))) {
      return wx.showToast({ title: '每条同义叫法 1–20 字，且不能含联系方式', icon: 'none' })
    }
    if (hasContact(title + description + tradeNote)) {
      return wx.showToast({ title: '不能填写联系方式', icon: 'none' })
    }
    const price = yuanToFen(form.priceYuan)
    if (price == null || price < 1 || price > 9999900) {
      return wx.showToast({ title: '标价需在 0.01–99999 元', icon: 'none' })
    }
    let originalPrice
    if ((form.originalYuan || '').trim()) {
      originalPrice = yuanToFen(form.originalYuan)
      if (originalPrice == null || originalPrice < 1) return wx.showToast({ title: '原价格式不对', icon: 'none' })
    }
    if (!this.data.images.length) return wx.showToast({ title: '至少 1 张图片', icon: 'none' })
    const category = this.data.categories[this.data.catIndex]
    const condition = this.data.conditions[this.data.condIndex]
    const meetup = this.data.meetups[this.data.meetupIndex]
    if (!category || !condition || !meetup) return wx.showToast({ title: '请选择分类、成色和面交点', icon: 'none' })
    const body = {
      title,
      description,
      categoryId: category.id,
      condition: condition.value,
      price,
      imageFileIds: this.data.images.map((x) => x.fileId),
      meetupBuildingId: meetup.id,
      aliases: aliasParts,
      tradeNote: tradeNote || null
    }
    if (originalPrice != null) body.originalPrice = originalPrice
    else if (this.editId) body.originalPrice = null
    const req = this.editId ? api.updateGoods(this.editId, body) : api.createGoods(body)
    req
      .then((g) => {
        wx.showToast({ title: this.editId ? '已保存' : '已发布', icon: 'success' })
        setTimeout(() => {
          wx.navigateTo({ url: '/pages/detail/detail?id=' + (g.id || this.editId) })
          this.editId = ''
          this._draftApplied = null
          this.setData({
            goodsId: '',
            images: [],
            form: emptyForm()
          })
        }, 400)
      })
      .catch(showError)
  },
  submitBook() {
    if (this._submitting) return
    const fields = this.bookFields()
    if (!fields) return
    const missing = this.data.bookSlots.find((slot) => {
      if (slot.role === 'COPYRIGHT' && !this.data.textbook) return false
      return !slot.fileId
    })
    if (missing) {
      const name = missing.role === 'COPYRIGHT' ? '版权页' : missing.label
      wx.showToast({ title: '请上传' + name, icon: 'none' })
      return
    }
    if (fields.isbn && !/^\d{10}$|^\d{13}$/.test(fields.isbn.replace(/[-\s]/g, ''))) {
      wx.showToast({ title: 'ISBN 为 10 或 13 位数字', icon: 'none' })
      return
    }
    const key = this.photoKey(fields.bookKind)
    if (this.data.assessmentId && this.data.assessmentStatus === 'DONE' && this._photoKey === key) {
      this.publishAssessed(fields)
      return
    }
    this._submitting = true
    wx.showLoading({ title: '正在评估成色', mask: true })
    const photos = this.data.bookSlots.filter((slot) => slot.fileId).map((slot) => ({ fileId: slot.fileId, role: slot.role }))
    api.createBookAssessment({ bookKind: fields.bookKind, title: fields.title, photos }).then((created) => {
      return this.pollAssessment(created.assessmentId)
    }).then((row) => {
      wx.hideLoading()
      this._submitting = false
      if (!row || row.status === 'QUEUED' || row.status === 'RUNNING') {
        this.setData({ assessmentHint: '评估还在进行，请稍后再试' })
        return
      }
      if (row.status !== 'DONE') {
        this._photoKey = ''
        this.setData({
          assessmentId: '',
          assessmentStatus: row.status || '',
          assessmentHint: row.hint || (row.status === 'NEED_RETAKE' ? '请按提示重拍' : '识别失败，请再试一次'),
          bookGradeIndex: -1
        })
        return
      }
      const gradeIndex = this.data.bookGrades.findIndex((item) => item.value === row.grade)
      this._photoKey = key
      this.setData({
        assessmentId: row.assessmentId,
        assessmentStatus: 'DONE',
        assessmentHint: row.hint || row.capReason || row.disclaimer || '请确认成色后再发布',
        bookGradeIndex: gradeIndex
      }, () => this.scheduleRange())
      if (gradeIndex < 0) wx.showToast({ title: '请自己选择成色后再发布', icon: 'none' })
      else wx.showToast({ title: '请确认成色后发布', icon: 'none' })
    }).catch((err) => {
      wx.hideLoading()
      this._submitting = false
      showError(err)
    })
  },
  publishAssessed(fields) {
    const grade = this.data.bookGrades[this.data.bookGradeIndex]
    if (!grade) {
      wx.showToast({ title: '请选择成色', icon: 'none' })
      return
    }
    this._submitting = true
    wx.showLoading({ title: '发布中', mask: true })
    api.publishBook({
      assessmentId: this.data.assessmentId,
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
    }).then((g) => {
      wx.hideLoading()
      this._submitting = false
      wx.showToast({ title: '已发布', icon: 'success' })
      setTimeout(() => {
        wx.navigateTo({ url: '/pages/detail/detail?id=' + g.id })
        this.clearAssessment()
        this._catChosen = false
        this.setData({ bookSlots: emptySlots(), form: emptyForm(), bookGradeIndex: -1 })
      }, 400)
    }).catch((err) => {
      wx.hideLoading()
      this._submitting = false
      showError(err)
    })
  },
  pollAssessment(id, left) {
    const remain = left == null ? 20 : left
    return api.bookAssessment(id).then((row) => {
      if (!row || (row.status !== 'QUEUED' && row.status !== 'RUNNING') || remain <= 0) return row
      return sleep(1000).then(() => this.pollAssessment(id, remain - 1))
    })
  },
  photoKey(bookKind) {
    return bookKind + '|' + this.data.bookSlots.map((slot) => slot.role + ':' + slot.fileId).join(',')
  },
  bookFields() {
    const form = this.data.form
    const title = (form.title || '').trim()
    const description = (form.description || '').trim()
    const tradeNote = (form.tradeNote || '').trim()
    const edition = (form.edition || '').trim()
    const isbn = (form.isbn || '').trim()
    if (chars(title) < 2 || chars(title) > 30) {
      wx.showToast({ title: '标题 2–30 字', icon: 'none' })
      return null
    }
    if (chars(description) < 1 || chars(description) > 500) {
      wx.showToast({ title: '描述 1–500 字', icon: 'none' })
      return null
    }
    if (chars(tradeNote) > 100 || chars(edition) > 40) {
      wx.showToast({ title: '版本 40 字内，交易说明 100 字内', icon: 'none' })
      return null
    }
    const aliasParts = (form.aliasesText || '').split(/[,，、\n]/).map((s) => s.trim()).filter(Boolean)
    if (aliasParts.length > 5 || aliasParts.some((part) => chars(part) > 20 || hasContact(part))) {
      wx.showToast({ title: '同义叫法最多 5 条，每条 1–20 字', icon: 'none' })
      return null
    }
    if (hasContact(title + description + tradeNote + edition + isbn)) {
      wx.showToast({ title: '不能填写联系方式', icon: 'none' })
      return null
    }
    const price = yuanToFen(form.priceYuan)
    if (price == null || price < 1 || price > 9999900) {
      wx.showToast({ title: '标价需在 0.01–99999 元', icon: 'none' })
      return null
    }
    let originalPrice = null
    if ((form.originalYuan || '').trim()) {
      originalPrice = yuanToFen(form.originalYuan)
      if (originalPrice == null || originalPrice < 1) {
        wx.showToast({ title: '原价格式不对', icon: 'none' })
        return null
      }
    }
    const kind = this.data.bookKinds[this.data.bookKindIndex]
    const meetup = this.data.meetups[this.data.meetupIndex]
    if (!kind || !meetup) {
      wx.showToast({ title: '请选择书类和面交点', icon: 'none' })
      return null
    }
    return { title, description, tradeNote, edition, isbn, aliasParts, price, originalPrice, bookKind: kind.value, meetup }
  }
})
