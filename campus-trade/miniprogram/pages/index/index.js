const api = require('../../utils/api')
const course = require('../../utils/course')
const { showError } = require('../../utils/request')
const { presentGoods, unwrapList } = require('../../utils/format')

const ICONS = ['books', 'digital', 'appliance', 'daily', 'sports', 'clothing', 'exam', 'other']

function decorateCategory(item) {
  const icon = ICONS.indexOf(item.icon) >= 0 ? item.icon : 'other'
  return Object.assign({}, item, { icon: icon })
}

Page({
  data: {
    statusBarHeight: 20,
    navBarHeight: 44,
    navSide: 96,
    categories: [],
    categoryId: 0,
    bookCategory: false,
    bookGrade: '',
    bookGrades: [],
    sort: 'latest',
    sorts: [
      { id: 'latest', name: '最新发布' },
      { id: 'nearby', name: '离我最近' },
      { id: 'price_asc', name: '价格从低到高' }
    ],
    list: [],
    courseLabel: '',
    showCategories: true,
    searchHint: '搜索教材、数码、日用',
    page: 1,
    hasMore: true,
    loading: false,
    error: ''
  },
  onLoad() {
    this._seq = 0
    this._loading = false
    this.measureNav()
  },
  onShow() {
    if (!course.ensure()) return
    const mode = course.get()
    const switched = this._mode && this._mode !== mode
    this._mode = mode
    const course2 = mode === 'course2'
    this.setData({
      courseLabel: course.name(mode),
      showCategories: !course2,
      searchHint: course2 ? '搜索书名' : '搜索教材、数码、日用'
    })
    getApp().refreshBadges()
    if (switched) {
      this.setData({
        categories: [],
        categoryId: 0,
        bookCategory: course2,
        bookGrade: course2 ? this.data.bookGrade : ''
      })
    }
    if (switched || !this.data.categories.length) this.loadCategories()
    if (this._shown) wx.pageScrollTo({ scrollTop: 0, duration: 0 })
    this._shown = true
    this.reload()
  },
  onPullDownRefresh() {
    this.reload().finally(() => wx.stopPullDownRefresh())
  },
  onReachBottom() {
    this.loadMore()
  },
  measureNav() {
    let sys = {}
    try {
      sys = wx.getWindowInfo()
    } catch (e) {
      sys = wx.getSystemInfoSync()
    }
    const windowWidth = sys.windowWidth || 375
    let menu = { top: (sys.statusBarHeight || 20) + 6, height: 32, left: windowWidth - 96 }
    try {
      const rect = wx.getMenuButtonBoundingClientRect()
      if (rect && rect.left) menu = rect
    } catch (e) {}
    const statusBarHeight = sys.statusBarHeight || 20
    const gap = Math.max(0, menu.top - statusBarHeight)
    this.setData({
      statusBarHeight: statusBarHeight,
      navBarHeight: gap * 2 + (menu.height || 32),
      navSide: Math.max(12, windowWidth - menu.left + 8)
    })
  },
  loadCategories() {
    if (this._catLoading) return
    this._catLoading = true
    Promise.all([api.categories(), api.ensureMeta()])
      .then(([data, meta]) => {
        const list = Array.isArray(data) ? data : (data && data.list) || []
        const categories = list.map(decorateCategory).filter((item) => course.allows(item))
        const categoryId = categories.some((item) => item.id === this.data.categoryId) ? this.data.categoryId : 0
        const selected = categories.find((item) => item.id === categoryId)
        const onlyBooks = categories.length > 0 && categories.every((item) => item.book)
        this.setData({
          categories,
          categoryId,
          bookGrades: (meta && meta.enums && meta.enums.bookGrade) || [],
          bookCategory: !!(selected && selected.book) || (course.get() === 'course2' && onlyBooks)
        })
      })
      .catch(showError)
      .finally(() => {
        this._catLoading = false
      })
  },
  query(page) {
    const q = { page: page, size: 20, sort: this.data.sort }
    if (this.data.categoryId) q.categoryId = this.data.categoryId
    else if (course.get() === 'course2' && this.data.categories.length === 1) q.categoryId = this.data.categories[0].id
    if (this.data.bookCategory && this.data.bookGrade) q.bookGrade = this.data.bookGrade
    return q
  },
  reload() {
    this._seq += 1
    this._loading = false
    this.setData({ page: 1, hasMore: true, list: [], error: '' })
    return this.fetch(1, true)
  },
  loadMore() {
    if (!this.data.hasMore || this._loading) return
    this.fetch(this.data.page + 1, false)
  },
  retry() {
    if (this.data.list.length) this.loadMore()
    else this.reload()
  },
  fetch(page, replace) {
    this._loading = true
    this._seq += 1
    const seq = this._seq
    this.setData({ loading: true, error: '' })
    return Promise.all([api.ensureMeta(), api.goods(this.query(page))])
      .then(([, data]) => {
        if (seq !== this._seq) return
        const box = unwrapList(data)
        const base = replace ? [] : this.data.list
        const seen = {}
        base.forEach((g) => {
          seen[g.id] = true
        })
        const rows = []
        box.list.forEach((g) => {
          if (!g || seen[g.id] || !course.allows(g)) return
          seen[g.id] = true
          rows.push(presentGoods(g))
        })
        if (!rows.length && box.hasMore && page < 8) return this.fetch(page + 1, replace)
        this._loading = false
        this.setData({
          list: base.concat(rows),
          page: page,
          hasMore: box.hasMore,
          loading: false
        })
      })
      .catch((err) => {
        if (seq !== this._seq) return
        this._loading = false
        this.setData({ loading: false, error: (err && err.message) || '加载失败' })
        showError(err)
      })
  },
  setCat(e) {
    const id = Number(e.currentTarget.dataset.id) || 0
    if (wx.vibrateShort) {
      wx.vibrateShort({ type: 'light', fail() {} })
    }
    const nextId = this.data.categoryId === id ? 0 : id
    const cat = this.data.categories.find((item) => item.id === nextId)
    const bookCategory = !!(cat && cat.book)
    this.setData({
      categoryId: nextId,
      bookCategory,
      bookGrade: bookCategory ? this.data.bookGrade : ''
    })
    this.reload()
  },
  setGrade(e) {
    const raw = e.currentTarget.dataset.id
    const grade = !raw || raw === 'ALL' ? '' : raw
    if (grade === this.data.bookGrade) return
    this.setData({ bookGrade: grade })
    this.reload()
  },
  setSort(e) {
    const sort = e.currentTarget.dataset.id
    if (!sort || sort === this.data.sort) return
    this.setData({ sort: sort })
    this.reload()
  },
  goNearby() {
    if (wx.vibrateShort) {
      wx.vibrateShort({ type: 'light', fail() {} })
    }
    if (this.data.sort === 'nearby') return
    this.setData({ sort: 'nearby' })
    this.reload()
  },
  goSearch() {
    wx.navigateTo({ url: '/pages/search/search' })
  },
  goPublish() {
    wx.switchTab({ url: '/pages/publish/publish' })
  },
  open(e) {
    wx.navigateTo({ url: '/pages/detail/detail?id=' + e.detail.id })
  }
})
