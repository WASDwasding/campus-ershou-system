const course = require('../../utils/course')
const draft = require('../../utils/publish-draft')

Page({
  data: draft.view(),
  onHide() {
    if (draft.isPicking()) this._pickerHid = true
    this.unbind()
  },
  onUnload() {
    this.unbind()
  },
  onShow() {
    if (!course.ensure()) return
    if (this._pickerHid) {
      this._pickerHid = false
      this.bind()
      return
    }
    const detailId = draft.takePublished()
    this.bind()
    if (detailId) {
      draft.boot()
      wx.navigateTo({ url: '/pages/detail/detail?id=' + detailId })
      return
    }
    draft.boot()
  },
  bind() {
    if (this._off) return
    this._off = draft.subscribe((data) => this.setData(data))
  },
  unbind() {
    if (!this._off) return
    this._off()
    this._off = null
  },
  goVerify() {
    wx.navigateTo({ url: '/pages/verify/verify' })
  },
  setF(e) {
    draft.setField(e.currentTarget.dataset.k, e.detail.value)
  },
  pickCat(e) {
    draft.chooseCategory(Number(e.currentTarget.dataset.index))
  },
  onBookKind(e) {
    draft.chooseBookKind(Number(e.detail.value))
  },
  makeDraft() {
    draft.generate()
  },
  choose() {
    draft.chooseImages()
  },
  delImg(e) {
    draft.removeImage(Number(e.currentTarget.dataset.i))
  },
  chooseSlot(e) {
    draft.chooseSlot(e.currentTarget.dataset.role)
  },
  clearSlot(e) {
    draft.clearSlot(e.currentTarget.dataset.role)
  },
  next() {
    draft.goInfo()
  }
})
