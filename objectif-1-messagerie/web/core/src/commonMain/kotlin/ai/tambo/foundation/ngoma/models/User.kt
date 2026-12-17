package ai.tambo.foundation.ngoma.models

import ai.tambo.tmodeler.field.common.TextField
import ai.tambo.tmodeler.field.common.IntField
import ai.tambo.tmodeler.model.TModel
import ai.tambo.tmodeler.model.TMignore
import ai.tambo.tmodeler.ms.Tms

class User : TModel<User>() {

    var name       = TextField().default("")
    var bio        = TextField().default("")
    var joinedAt   = TextField().default("0")
    var identifier = TextField().default("").unique()
    var password   = TextField().default("")
    var verified   = IntField().default(0)
    var deleted    = IntField().default(0)

    @TMignore var name_       by name
    @TMignore var bio_        by bio
    @TMignore var joinedAt_   by joinedAt
    @TMignore var identifier_ by identifier
    @TMignore var password_   by password
    @TMignore var verified_   by verified
    @TMignore var deleted_    by deleted

    companion object {
        val tms by lazy { Tms(User::class) }
    }
}