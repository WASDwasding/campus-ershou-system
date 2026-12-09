const KEY = 'ct_course'

function get() {
  const value = wx.getStorageSync(KEY)
  return value === 'course1' || value === 'course2' ? value : ''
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
  const book = isBook(item)
  return get() === 'course2' ? book : !book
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

module.exports = { get, set, clear, isBook, allows, ensure }
