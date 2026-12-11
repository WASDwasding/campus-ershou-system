const api = require('../../utils/api')
const course = require('../../utils/course')
const { showError } = require('../../utils/request')
const { presentGoods, unwrapList, yuanToFen, chars } = require('../../utils/format')

Page({
  data: {
    keyword: '',
    minYuan: '',
    maxYuan: '',
    meetups: [],
    meetupNames: ['全部面交点'],
    meetupIndex: 0,
    bookGrade: '',
    bookGrades: [],
    list: [],
    searched: false,
    loading: false,
    error: ''
  },
  onLoad() {
    this._seq = 0
  },
  onShow() {
    if (!course.ensure()) return
    if (this.data.meetups.length || this._meetupLoading) return
    this._meetupLoading = true
    api.ensureMeta().then((meta) => {
      this.setData({ bookGrades: (meta && meta.enums && meta.enums.bookGrade) || [] })
    }).catch(() => {})
    api.buildings({ meetupOnly: true }).then((data) => {
      const meetups = Array.isArray(data) ? data : (data && data.list) || []
      this.setData({
        meetups,
        meetupNames: ['全部面交点'].concat(meetups.map((b) => b.name))
      })
    }).catch(showError).finally(() => {
      this._meetupLoading = false
    })
  },
  onQ(e) { this.setData({ keyword: e.detail.value }) },
  onMin(e) { this.setData({ minYuan: e.detail.value }) },
  onMax(e) { this.setData({ maxYuan: e.detail.value }) },
  onMeetup(e) { this.setData({ meetupIndex: Number(e.detail.value) }) },
  setGrade(e) {
    const raw = e.currentTarget.dataset.id
    const grade = !raw || raw === 'ALL' ? '' : raw
    if (grade === this.data.bookGrade) return
    this.setData({ bookGrade: grade }, () => {
      if (this.data.searched) this.go()
    })
  },
  go() {
    const keyword = (this.data.keyword || '').trim()
    if (keyword && (chars(keyword) < 1 || chars(keyword) > 30)) {
      wx.showToast({ title: '关键词 1–30 字', icon: 'none' })
      return
    }
    const q = { page: 1, size: 20, sort: 'latest' }
    if (keyword) q.keyword = keyword
    if (this.data.minYuan) {
      const fen = yuanToFen(this.data.minYuan)
      if (fen == null) return wx.showToast({ title: '最低价格式不对', icon: 'none' })
      q.minPrice = fen
    }
    if (this.data.maxYuan) {
      const fen = yuanToFen(this.data.maxYuan)
      if (fen == null) return wx.showToast({ title: '最高价格式不对', icon: 'none' })
      q.maxPrice = fen
    }
    const meetup = this.data.meetupIndex > 0 ? this.data.meetups[this.data.meetupIndex - 1] : null
    if (meetup) q.meetupBuildingId = meetup.id
    if (this.data.bookGrade) q.bookGrade = this.data.bookGrade
    const booksOnly = course.get() === 'course2'
    const ready = booksOnly
      ? api.categories().then((data) => {
          const list = Array.isArray(data) ? data : (data && data.list) || []
          const books = list.filter((item) => item && (item.book || item.icon === 'books'))
          if (books.length === 1) q.categoryId = books[0].id
        }).catch(() => {})
      : Promise.resolve()
    this._seq += 1
    const seq = this._seq
    this.setData({ loading: true, error: '' })
    ready.then(() => Promise.all([api.ensureMeta(), api.goods(q)]))
      .then(([, data]) => {
        if (seq !== this._seq) return
        const seen = {}
        const list = unwrapList(data).list.filter((g) => {
          if (!g || seen[g.id] || !course.allows(g)) return false
          seen[g.id] = true
          return true
        })
        this.setData({ list: list.map(presentGoods), searched: true, loading: false })
      })
      .catch((err) => {
        if (seq !== this._seq) return
        this.setData({ list: [], searched: true, loading: false, error: (err && err.message) || '搜索失败' })
        showError(err)
      })
  },
  open(e) {
    wx.navigateTo({ url: '/pages/detail/detail?id=' + e.currentTarget.dataset.id })
  }
})
