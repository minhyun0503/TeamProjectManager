
module TeamProjectManager {//이 프로젝트의 모듈 이름
    requires java.sql;//데이터베이스 연결 기능 모듈 사용
    requires java.desktop;//Swing과 같은 GUI 기능 모듈 사용
    requires java.prefs;//아이디 저장(Preferences) 기능 모듈 사용 — 로그인·팀원 담당 추가
}