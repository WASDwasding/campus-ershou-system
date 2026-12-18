const KEY = 'ct_course'

const NAMES = {
  course1: '软件设计与体系结构',
  course2: '软件需求工程'
}

function get() {
  const value = wx.getStorageSync(KEY)
  return value === 'course1' || value === 'course2' ? value : ''
}

function name(mode) {
  return NAMES[mode || get()] || ''
}

function label(mode) {
  const value = mode || get()
  if (value === 'course1') return '课程1 · ' + NAMES.course1
  if (value === 'course2') return '课程2 · ' + NAMES.course2
  return ''
}

function set(value) {
  if (value === 'course1' || value === 'course2') wx.setStorageSync(KEY, value)
}

function clear() {
  wx.removeStorageSync(KEY)
}

function isBook(item) {
  if (!item) return false
  if (item.book === true || item.icon === 'books') return true
  const category = item.category
  return !!(category && (category.book || category.icon === 'books'))
}

function allows(item) {
  if (get() !== 'course2') return true
  return isBook(item)
}

function ensure() {
  const session = require('./session')
  if (!session.token()) {
    wx.reLaunch({ url: '/pages/login/login' })
    return false
  }
  if (!get()) {
    const pages = getCurrentPages()
    const current = pages.length ? pages[pages.length - 1] : null
    if (!current || current.route !== 'pages/course/course') {
      wx.reLaunch({ url: '/pages/course/course' })
    }
    return false
  }
  return true
}

module.exports = { get, set, clear, name, label, isBook, allows, ensure }
