import type { components } from '../../api/schema';

export type NameMode = components['schemas']['NameMode'];

export const NAME_MODE_TITLE = '이름 방식';

export const NAME_MODE_CHOICES: readonly {
  value: NameMode;
  title: string;
  text: string;
}[] = [
  {
    value: 'REAL',
    title: '실명 시즌',
    text: '지금 상장된 종목의 이름과 그 종목의 실제 과거 수익률로 진행합니다.',
  },
  {
    value: 'BLIND',
    title: '블라인드 시즌',
    text: '개별 종목의 이름을 가리고 업종과 포지션만 보여 줍니다. 실제 이름은 시즌이 끝나면 복기에서 공개됩니다.',
  },
];

export const BLIND_MODE_NOTE =
  '블라인드 시즌은 점수를 계산하지만 아직 레이팅과 리더보드에는 넣지 않습니다.';

export const TRAINING_NOTICE =
  '과거의 실제 달을 재조합한 가상의 시장입니다. 어떤 종목의 미래도 예측하지 않습니다.';
