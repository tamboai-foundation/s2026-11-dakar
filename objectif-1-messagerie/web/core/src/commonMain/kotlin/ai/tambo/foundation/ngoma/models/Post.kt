package ai.tambo.foundation.ngoma.models

import ai.tambo.tmodeler.field.common.TextField
import ai.tambo.tmodeler.field.common.IntField
import ai.tambo.tmodeler.model.TModel
import ai.tambo.tmodeler.model.TMignore
import ai.tambo.tmodeler.ms.Tms

class Post : TModel<Post>() {

    var authorId  = IntField().default(0)
    var caption   = TextField().default("")
    var mediaUrl  = TextField().default("")
    var mediaType = TextField().default("")
    var time      = TextField().default("0")
    var edited    = IntField().default(0)
    var deleted   = IntField().default(0)
    var likesJson = TextField().default("[]")

    @TMignore var authorId_  by authorId
    @TMignore var caption_   by caption
    @TMignore var mediaUrl_  by mediaUrl
    @TMignore var mediaType_ by mediaType
    @TMignore var time_      by time
    @TMignore var edited_    by edited
    @TMignore var deleted_   by deleted
    @TMignore var likesJson_ by likesJson

    companion object {
        val tms by lazy { Tms(Post::class) }
    }
}