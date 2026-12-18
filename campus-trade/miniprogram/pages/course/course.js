const session = require('../../utils/session')
const course = require('../../utils/course')

Page({
  data: {
    current: '',
    titles: {
      course1: course.label('course1'),
      course2: course.label('course2')
    }
  },
  onShow() {
    if (!session.token()) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.setData({ current: course.get() })
  },
  pick(e) {
    const mode = e.currentTarget.dataset.mode
    if (mode !== 'course1' && mode !== 'course2') return
    course.set(mode)
    wx.switchTab({ url: '/pages/index/index' })
  }
})
