package com.contentria.member.domain.profile

import java.security.SecureRandom
import java.util.Random

/**
 * 신규 가입 계정을 위한 무작위 표시 이름을 생성합니다.
 *
 * 유일성 보장은 이 클래스의 책임이 아니며, 호출자가 중복 여부를 확인하거나 `profiles.display_name` 유일성 제약조건 충돌 시 새 후보로 재시도합니다.
 * 단위 테스트에서 시드가 고정된 [Random]을 주입할 수 있도록 일반 클래스로 두고 애플리케이션 설정에서 빈으로 등록합니다.
 */
class DisplayNameGenerator(
    private val random: Random = SecureRandom(),
) {

    fun generate(): String {
        val adjective = ADJECTIVES[random.nextInt(ADJECTIVES.size)]
        val noun = NOUNS[random.nextInt(NOUNS.size)]
        val suffix = random.nextInt(9000) + 1000
        return "${adjective}_${noun}_$suffix"
    }

    private companion object {

        val ADJECTIVES = listOf(
            "행복한", "즐거운", "멋진", "귀여운", "배고픈", "용감한", "상냥한", "친절한",
            "똑똑한", "빛나는", "차가운", "따뜻한", "고요한", "활기찬", "신비로운", "평화로운",
            "명랑한", "순수한", "소박한", "거대한", "작은", "빠른", "느린", "강력한", "온화한",
        )

        val NOUNS = listOf(
            "다람쥐", "고양이", "강아지", "호랑이", "판다", "여우", "토끼", "부엉이",
            "돌고래", "햄스터", "코알라", "북극곰", "펭귄", "사자", "코끼리", "기린",
            "물범", "알파카", "수달", "라쿤", "쿼카", "나무늘보", "고슴도치", "두더지", "비둘기",
        )
    }
}
