const course = require('../../utils/course')
const draft = require('../../utils/publish-draft')

Page({
  data: draft.view(),
  onShow() {
    if (!course.ensure()) return
    if (!draft.guard()) return
    this.bind()
  },
  onHide() {
    this.unbind()
  },
  onUnload() {
    this.unbind()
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
  setF(e) {
    draft.setField(e.currentTarget.dataset.k, e.detail.value)
  },
  onCond(e) {
    draft.chooseCondition(Number(e.detail.value))
  },
  next() {
    draft.goMeet()
  }
})
