package com.groupware.common;

public interface CurrentAccountProvider {

    /**
     * 지금 로그인한 계정 번호를 돌려준다.
     * 로그인 정보가 없으면 오류로 멈춘다.
     * 등록자/수정자를 채우는 인터셉터가 사용한다.
     */
    Long currentAccountId();
}
